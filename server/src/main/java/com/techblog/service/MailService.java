package com.techblog.service;

import com.techblog.config.BlogProperties;
import com.techblog.web.ApiException;
import com.techblog.web.dto.MailSendRequest;
import jakarta.mail.Address;
import jakarta.mail.BodyPart;
import jakarta.mail.FetchProfile;
import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.Transport;
import jakarta.mail.UIDFolder;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeUtility;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

@Service
public class MailService {
    private final BlogProperties props;
    private final Path accountFile = Path.of("data", "mail-account.json");
    private final Object storeLock = new Object();
    private Store cachedStore;
    private String cachedUser;
    private String cachedPassword;

    public MailService(BlogProperties props) {
        this.props = props;
    }

    public Mono<Map<String, Object>> status() {
        return Mono.fromCallable(() -> {
            Account acc = loadAccount();
            Map<String, Object> m = new HashMap<>();
            m.put("user", acc.user);
            m.put("configured", acc.password != null && !acc.password.isBlank());
            m.put("imapHost", props.mailImapHost());
            m.put("smtpHost", props.mailSmtpHost());
            return m;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<Map<String, Object>> saveAccount(String user, String password) {
        return Mono.fromCallable(() -> {
            String u = user == null || user.isBlank() ? defaultUser() : user.trim();
            if (password == null || password.isBlank()) {
                throw ApiException.badRequest("请填写邮箱密码");
            }
            Files.createDirectories(accountFile.getParent());
            String json = "{\"user\":\"" + escapeJson(u) + "\",\"password\":\"" + escapeJson(password) + "\"}";
            Files.writeString(accountFile, json, StandardCharsets.UTF_8);
            synchronized (storeLock) {
                closeCachedStore();
            }
            Map<String, Object> m = new HashMap<>();
            m.put("ok", true);
            m.put("user", u);
            m.put("configured", true);
            return m;
        }).subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<Map<String, Object>> unreadCount() {
        return withFolder("INBOX", Folder.READ_ONLY, (f, uidFolder) -> {
            int unread = Math.max(0, f.getUnreadMessageCount());
            return Map.<String, Object>of("unread", unread);
        }).onErrorReturn(Map.of("unread", 0));
    }

    public Mono<Map<String, Object>> listFolders() {
        return withStore(store -> {
            List<Map<String, Object>> items = new ArrayList<>();
            for (Folder f : store.getDefaultFolder().list("*")) {
                if ((f.getType() & Folder.HOLDS_MESSAGES) == 0) continue;
                Map<String, Object> row = new HashMap<>();
                row.put("name", f.getFullName());
                row.put("label", folderLabel(f.getFullName()));
                items.add(row);
            }
            if (items.isEmpty()) {
                Map<String, Object> inbox = new HashMap<>();
                inbox.put("name", "INBOX");
                inbox.put("label", "收件箱");
                items.add(inbox);
            }
            return Map.<String, Object>of("items", items);
        });
    }

    public Mono<Map<String, Object>> listMessages(String folderName, int limit) {
        String folder = folderName == null || folderName.isBlank() ? "INBOX" : folderName;
        int size = Math.min(80, Math.max(1, limit));
        return withFolder(folder, Folder.READ_ONLY, (f, uidFolder) -> {
            int count = f.getMessageCount();
            if (count <= 0) {
                return Map.<String, Object>of("items", List.of(), "folder", folder, "total", 0);
            }
            int start = Math.max(1, count - size + 1);
            Message[] msgs = f.getMessages(start, count);
            FetchProfile fp = new FetchProfile();
            fp.add(FetchProfile.Item.ENVELOPE);
            fp.add(FetchProfile.Item.FLAGS);
            fp.add(UIDFolder.FetchProfileItem.UID);
            f.fetch(msgs, fp);
            List<Map<String, Object>> items = new ArrayList<>();
            for (int i = msgs.length - 1; i >= 0; i--) {
                items.add(brief(msgs[i], uidFolder));
            }
            Map<String, Object> result = new HashMap<>();
            result.put("items", items);
            result.put("folder", folder);
            result.put("total", count);
            return result;
        });
    }

    public Mono<Map<String, Object>> readMessage(String folderName, long uid) {
        String folder = folderName == null || folderName.isBlank() ? "INBOX" : folderName;
        return withFolder(folder, Folder.READ_WRITE, (f, uidFolder) -> {
            Message msg = uidFolder.getMessageByUID(uid);
            if (msg == null) {
                throw ApiException.notFound("邮件不存在");
            }
            msg.setFlag(Flags.Flag.SEEN, true);
            Map<String, Object> m = brief(msg, uidFolder);
            BodyBits bits = extract(msg);
            m.put("text", bits.text);
            m.put("html", bits.html);
            m.put("attachments", bits.attachments);
            m.put("messageId", header(msg, "Message-ID"));
            return m;
        });
    }

    public Mono<Map<String, Object>> send(MailSendRequest req) {
        return Mono.fromCallable(() -> {
            Account acc = requireAccount();
            Properties p = new Properties();
            p.put("mail.smtp.host", props.mailSmtpHost());
            p.put("mail.smtp.port", String.valueOf(props.mailSmtpPort()));
            p.put("mail.smtp.auth", "true");
            p.put("mail.smtp.ssl.enable", "true");
            p.put("mail.smtp.ssl.protocols", "TLSv1.2");
            Session session = Session.getInstance(p);
            MimeMessage msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(acc.user));
            msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(req.to(), false));
            if (req.cc() != null && !req.cc().isBlank()) {
                msg.setRecipients(Message.RecipientType.CC, InternetAddress.parse(req.cc(), false));
            }
            msg.setSubject(req.subject(), StandardCharsets.UTF_8.name());
            msg.setText(req.body() == null ? "" : req.body(), StandardCharsets.UTF_8.name());
            if (req.inReplyTo() != null && !req.inReplyTo().isBlank()) {
                msg.setHeader("In-Reply-To", req.inReplyTo());
                msg.setHeader("References", req.inReplyTo());
            }
            msg.setSentDate(new java.util.Date());
            Transport transport = session.getTransport("smtp");
            try {
                transport.connect(props.mailSmtpHost(), props.mailSmtpPort(), acc.user, acc.password);
                transport.sendMessage(msg, msg.getAllRecipients());
            } finally {
                transport.close();
            }
            return Map.<String, Object>of("ok", true);
        }).subscribeOn(Schedulers.boundedElastic())
                .onErrorMap(this::wrapMailError);
    }

    private Map<String, Object> brief(Message msg, UIDFolder uidFolder) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("uid", uidFolder.getUID(msg));
        String subject = msg.getSubject();
        if (subject == null || subject.isBlank()) subject = "(无主题)";
        else {
            try {
                subject = MimeUtility.decodeText(subject);
            } catch (Exception ignored) {
            }
        }
        m.put("subject", subject);
        m.put("from", addresses(msg.getFrom()));
        m.put("to", addresses(msg.getRecipients(Message.RecipientType.TO)));
        m.put("seen", msg.isSet(Flags.Flag.SEEN));
        Instant when = null;
        if (msg.getSentDate() != null) when = msg.getSentDate().toInstant();
        else if (msg.getReceivedDate() != null) when = msg.getReceivedDate().toInstant();
        m.put("sentAt", when);
        return m;
    }

    private BodyBits extract(Part part) throws Exception {
        BodyBits bits = new BodyBits();
        fill(part, bits);
        return bits;
    }

    private void fill(Part part, BodyBits bits) throws Exception {
        if (part.isMimeType("text/plain") && bits.text.isEmpty() && !Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition())) {
            Object c = part.getContent();
            bits.text = c == null ? "" : String.valueOf(c);
            return;
        }
        if (part.isMimeType("text/html") && bits.html.isEmpty() && !Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition())) {
            Object c = part.getContent();
            bits.html = c == null ? "" : String.valueOf(c);
            return;
        }
        if (part.isMimeType("multipart/*")) {
            Multipart mp = (Multipart) part.getContent();
            for (int i = 0; i < mp.getCount(); i++) {
                BodyPart bp = mp.getBodyPart(i);
                String disp = bp.getDisposition();
                String filename = bp.getFileName();
                if (Part.ATTACHMENT.equalsIgnoreCase(disp) || (filename != null && !filename.isBlank()
                        && !bp.isMimeType("text/plain") && !bp.isMimeType("text/html"))) {
                    Map<String, Object> a = new HashMap<>();
                    a.put("name", filename == null ? "attachment" : MimeUtility.decodeText(filename));
                    a.put("size", bp.getSize());
                    bits.attachments.add(a);
                } else {
                    fill(bp, bits);
                }
            }
        }
    }

    private String addresses(Address[] arr) {
        if (arr == null || arr.length == 0) return "";
        StringBuilder sb = new StringBuilder();
        for (Address a : arr) {
            if (sb.length() > 0) sb.append(", ");
            String text = a.toString();
            try {
                text = MimeUtility.decodeText(text);
            } catch (Exception ignored) {
            }
            sb.append(text);
        }
        return sb.toString();
    }

    private String header(Message msg, String name) throws Exception {
        String[] v = msg.getHeader(name);
        return v == null || v.length == 0 ? "" : v[0];
    }

    private String folderLabel(String name) {
        if (name == null) return "";
        String n = name.toLowerCase();
        if (n.equals("inbox")) return "收件箱";
        if (n.contains("sent") || name.contains("已发送")) return "已发送";
        if (n.contains("draft") || name.contains("草稿")) return "草稿箱";
        if (n.contains("trash") || n.contains("deleted") || name.contains("已删除")) return "已删除";
        if (n.contains("junk") || n.contains("spam") || name.contains("垃圾")) return "垃圾邮件";
        return name;
    }

    private <T> Mono<T> withStore(StoreFn<T> fn) {
        return Mono.fromCallable(() -> {
            Account acc = requireAccount();
            synchronized (storeLock) {
                try {
                    return fn.apply(cachedStore(acc));
                } catch (Exception first) {
                    closeCachedStore();
                    try {
                        return fn.apply(cachedStore(acc));
                    } catch (Exception second) {
                        closeCachedStore();
                        throw second;
                    }
                }
            }
        }).subscribeOn(Schedulers.boundedElastic())
                .onErrorMap(this::wrapMailError);
    }

    private <T> Mono<T> withFolder(String folderName, int mode, FolderFn<T> fn) {
        return withStore(store -> {
            Folder folder = store.getFolder(folderName);
            if (folder == null || !folder.exists()) {
                throw ApiException.notFound("文件夹不存在");
            }
            folder.open(mode);
            try {
                UIDFolder uidFolder = (UIDFolder) folder;
                return fn.apply(folder, uidFolder);
            } finally {
                folder.close(false);
            }
        });
    }

    private Store cachedStore(Account acc) throws Exception {
        if (cachedStore != null && cachedStore.isConnected()
                && acc.user.equals(cachedUser) && acc.password.equals(cachedPassword)) {
            return cachedStore;
        }
        closeCachedStore();
        Session session = Session.getInstance(imapProps());
        cachedStore = session.getStore("imaps");
        cachedStore.connect(props.mailImapHost(), props.mailImapPort(), acc.user, acc.password);
        cachedUser = acc.user;
        cachedPassword = acc.password;
        return cachedStore;
    }

    private void closeCachedStore() {
        if (cachedStore != null) {
            try {
                cachedStore.close();
            } catch (Exception ignored) {
            }
        }
        cachedStore = null;
        cachedUser = null;
        cachedPassword = null;
    }

    private Properties imapProps() {
        Properties p = new Properties();
        p.put("mail.imaps.host", props.mailImapHost());
        p.put("mail.imaps.port", String.valueOf(props.mailImapPort()));
        p.put("mail.imaps.ssl.enable", "true");
        p.put("mail.imaps.connectiontimeout", "8000");
        p.put("mail.imaps.timeout", "12000");
        p.put("mail.store.protocol", "imaps");
        return p;
    }

    private Account requireAccount() {
        Account acc = loadAccount();
        if (acc.password == null || acc.password.isBlank()) {
            throw ApiException.badRequest("尚未配置邮箱密码，请先在邮件页填写网页登录密码");
        }
        return acc;
    }

    private Account loadAccount() {
        Account acc = new Account();
        acc.user = defaultUser();
        acc.password = props.mailPassword() == null ? "" : props.mailPassword();
        try {
            if (Files.isRegularFile(accountFile)) {
                String json = Files.readString(accountFile, StandardCharsets.UTF_8);
                String fileUser = jsonField(json, "user");
                String filePass = jsonField(json, "password");
                if (fileUser != null && !fileUser.isBlank()) acc.user = fileUser;
                if (filePass != null && !filePass.isBlank()) acc.password = filePass;
            }
        } catch (Exception ignored) {
        }
        return acc;
    }

    private String defaultUser() {
        return props.mailUser() == null || props.mailUser().isBlank()
                ? "admin@zhangjingliang.com"
                : props.mailUser();
    }

    private String jsonField(String json, String key) {
        String needle = "\"" + key + "\"";
        int i = json.indexOf(needle);
        if (i < 0) return null;
        int colon = json.indexOf(':', i + needle.length());
        int q1 = json.indexOf('"', colon + 1);
        if (q1 < 0) return null;
        StringBuilder sb = new StringBuilder();
        for (int p = q1 + 1; p < json.length(); p++) {
            char c = json.charAt(p);
            if (c == '\\' && p + 1 < json.length()) {
                sb.append(json.charAt(++p));
                continue;
            }
            if (c == '"') break;
            sb.append(c);
        }
        return sb.toString();
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private Throwable wrapMailError(Throwable e) {
        if (e instanceof ApiException) return e;
        String msg = e.getMessage() == null ? "邮箱连接失败" : e.getMessage();
        return ApiException.badRequest(msg);
    }

    private static final class Account {
        String user;
        String password;
    }

    private static final class BodyBits {
        String text = "";
        String html = "";
        List<Map<String, Object>> attachments = new ArrayList<>();
    }

    @FunctionalInterface
    private interface StoreFn<T> {
        T apply(Store store) throws Exception;
    }

    @FunctionalInterface
    private interface FolderFn<T> {
        T apply(Folder folder, UIDFolder uidFolder) throws Exception;
    }
}
