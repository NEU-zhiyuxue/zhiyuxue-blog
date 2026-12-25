package com.techblog.web;

import com.techblog.service.AuthService;
import com.techblog.service.CommentService;
import com.techblog.service.DocumentService;
import com.techblog.service.CourseScheduleService;
import com.techblog.service.FocusSessionService;
import com.techblog.service.KbShareService;
import com.techblog.service.KnowledgeBaseService;
import com.techblog.service.MailService;
import com.techblog.service.ScheduleItemService;
import com.techblog.service.UploadService;
import com.techblog.web.dto.CommentRequest;
import com.techblog.web.dto.CourseScheduleRequest;
import com.techblog.web.dto.DocRequest;
import com.techblog.web.dto.FocusSessionRequest;
import com.techblog.web.dto.KbRequest;
import com.techblog.web.dto.LoginRequest;
import com.techblog.web.dto.MailAccountRequest;
import com.techblog.web.dto.MailSendRequest;
import com.techblog.web.dto.ScheduleItemRequest;
import com.techblog.web.dto.ShareRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AuthService authService;
    private final KnowledgeBaseService kbService;
    private final DocumentService documentService;
    private final CommentService commentService;
    private final UploadService uploadService;
    private final KbShareService shareService;
    private final MailService mailService;
    private final FocusSessionService focusSessionService;
    private final ScheduleItemService scheduleItemService;
    private final CourseScheduleService courseScheduleService;

    public AdminController(
            AuthService authService,
            KnowledgeBaseService kbService,
            DocumentService documentService,
            CommentService commentService,
            UploadService uploadService,
            KbShareService shareService,
            MailService mailService,
            FocusSessionService focusSessionService,
            ScheduleItemService scheduleItemService,
            CourseScheduleService courseScheduleService
    ) {
        this.authService = authService;
        this.kbService = kbService;
        this.documentService = documentService;
        this.commentService = commentService;
        this.uploadService = uploadService;
        this.shareService = shareService;
        this.mailService = mailService;
        this.focusSessionService = focusSessionService;
        this.scheduleItemService = scheduleItemService;
        this.courseScheduleService = courseScheduleService;
    }

    @PostMapping("/login")
    public Mono<Map<String, Object>> login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @GetMapping("/me")
    public Mono<Map<String, Object>> me(Authentication auth) {
        return authService.requireUser(auth.getName()).map(u -> Map.of(
                "id", u.getId(),
                "username", u.getUsername(),
                "accountSlug", u.getAccountSlug(),
                "displayName", u.getDisplayName()
        ));
    }

    @GetMapping("/stats")
    public Mono<Map<String, Object>> stats() {
        return kbService.adminStats();
    }

    @GetMapping("/knowledge-bases")
    public Mono<Map<String, Object>> listKb() {
        return kbService.adminListMaps().map(list -> Map.of("items", list));
    }

    @PostMapping("/knowledge-bases")
    public Mono<Map<String, Object>> createKb(Authentication auth, @Valid @RequestBody KbRequest req) {
        return authService.requireUser(auth.getName())
                .flatMap(u -> kbService.create(u, req))
                .map(kb -> Map.of("ok", true, "item", kbService.toKbMap(kb)));
    }

    @PutMapping("/knowledge-bases/{id}")
    public Mono<Map<String, Object>> updateKb(@PathVariable Long id, @Valid @RequestBody KbRequest req) {
        return kbService.update(id, req).map(kb -> Map.of("ok", true, "item", kbService.toKbMap(kb)));
    }

    @DeleteMapping("/knowledge-bases/{id}")
    public Mono<Map<String, Object>> deleteKb(@PathVariable Long id) {
        return kbService.delete(id).thenReturn(Map.of("ok", true));
    }

    @GetMapping("/knowledge-bases/{kbId}/shares")
    public Mono<Map<String, Object>> listShares(@PathVariable Long kbId) {
        return shareService.list(kbId).map(items -> Map.of("items", items));
    }

    @PostMapping("/knowledge-bases/{kbId}/shares")
    public Mono<Map<String, Object>> createShare(@PathVariable Long kbId, @Valid @RequestBody ShareRequest req) {
        return shareService.create(kbId, req.duration()).map(item -> Map.of("ok", true, "item", item));
    }

    @DeleteMapping("/knowledge-bases/{kbId}/shares/{shareId}")
    public Mono<Map<String, Object>> deleteShare(@PathVariable Long kbId, @PathVariable Long shareId) {
        return shareService.delete(kbId, shareId).thenReturn(Map.of("ok", true));
    }

    @GetMapping("/knowledge-bases/{kbId}/documents")
    public Mono<Map<String, Object>> listDocs(@PathVariable Long kbId) {
        return documentService.listByKb(kbId)
                .flatMap(documentService::toAdminMap)
                .collectList()
                .map(items -> Map.of("items", items));
    }

    @PostMapping("/knowledge-bases/{kbId}/documents")
    public Mono<Map<String, Object>> createDoc(@PathVariable Long kbId, @RequestBody DocRequest req) {
        return documentService.create(kbId, req).map(item -> Map.of("ok", true, "item", item));
    }

    @GetMapping("/documents/{id}")
    public Mono<Map<String, Object>> getDoc(@PathVariable Long id) {
        return documentService.getAdmin(id).flatMap(documentService::toAdminMap);
    }

    @PutMapping("/documents/{id}")
    public Mono<Map<String, Object>> updateDoc(@PathVariable Long id, @RequestBody DocRequest req) {
        return documentService.update(id, req).map(item -> Map.of("ok", true, "item", item));
    }

    @DeleteMapping("/documents/{id}")
    public Mono<Map<String, Object>> softDeleteDoc(@PathVariable Long id) {
        return documentService.softDelete(id).thenReturn(Map.of("ok", true));
    }

    @GetMapping("/recycle")
    public Mono<Map<String, Object>> recycle() {
        return documentService.listRecycled().collectList().map(items -> Map.of("items", items));
    }

    @PostMapping("/recycle/{id}/restore")
    public Mono<Map<String, Object>> restore(@PathVariable Long id) {
        return documentService.restore(id).map(item -> Map.of("ok", true, "item", item));
    }

    @DeleteMapping("/recycle/{id}")
    public Mono<Map<String, Object>> hardDelete(@PathVariable Long id) {
        return documentService.hardDelete(id).thenReturn(Map.of("ok", true));
    }

    @GetMapping("/tags")
    public Mono<Map<String, Object>> tags() {
        return documentService.listTags()
                .map(t -> Map.of("id", t.getId(), "name", t.getName()))
                .collectList()
                .map(items -> Map.of("items", items));
    }

    @GetMapping("/comments")
    public Mono<Map<String, Object>> comments(@RequestParam(required = false) String status) {
        return commentService.listAdmin(status).collectList().map(items -> Map.of("items", items));
    }

    @PutMapping("/comments/{id}")
    public Mono<Map<String, Object>> moderateComment(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return commentService.moderate(id, body.getOrDefault("status", "approved"))
                .map(item -> Map.of("ok", true, "item", item));
    }

    @DeleteMapping("/comments/{id}")
    public Mono<Map<String, Object>> deleteComment(@PathVariable Long id) {
        return commentService.delete(id).thenReturn(Map.of("ok", true));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<Map<String, Object>> upload(@RequestPart("file") FilePart file) {
        return uploadService.upload(file).map(item -> Map.of("ok", true, "item", item));
    }

    @GetMapping("/mail/status")
    public Mono<Map<String, Object>> mailStatus() {
        return mailService.status();
    }

    @PostMapping("/mail/account")
    public Mono<Map<String, Object>> mailAccount(@RequestBody MailAccountRequest req) {
        return mailService.saveAccount(req.user(), req.password());
    }

    @GetMapping("/mail/unread")
    public Mono<Map<String, Object>> mailUnread() {
        return mailService.unreadCount();
    }

    @GetMapping("/mail/folders")
    public Mono<Map<String, Object>> mailFolders() {
        return mailService.listFolders();
    }

    @GetMapping("/mail/messages")
    public Mono<Map<String, Object>> mailMessages(
            @RequestParam(defaultValue = "INBOX") String folder,
            @RequestParam(defaultValue = "40") int limit
    ) {
        return mailService.listMessages(folder, limit);
    }

    @GetMapping("/mail/messages/{uid}")
    public Mono<Map<String, Object>> mailRead(
            @PathVariable long uid,
            @RequestParam(defaultValue = "INBOX") String folder
    ) {
        return mailService.readMessage(folder, uid);
    }

    @PostMapping("/mail/send")
    public Mono<Map<String, Object>> mailSend(@Valid @RequestBody MailSendRequest req) {
        return mailService.send(req);
    }

    @GetMapping("/search")
    public Mono<Map<String, Object>> search(
            Authentication auth,
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return authService.requireUser(auth.getName())
                .flatMap(u -> documentService.search(q, page, size, true));
    }

    @GetMapping("/focus-sessions")
    public Mono<Map<String, Object>> listFocus(Authentication auth) {
        return authService.requireUser(auth.getName())
                .flatMap(u -> focusSessionService.listForUser(u.getId()));
    }

    @PostMapping("/focus-sessions")
    public Mono<Map<String, Object>> createFocus(Authentication auth, @Valid @RequestBody FocusSessionRequest req) {
        return authService.requireUser(auth.getName())
                .flatMap(u -> focusSessionService.create(u, req))
                .map(item -> Map.of("ok", true, "item", focusSessionService.toMap(item)));
    }

    @GetMapping("/todos")
    public Mono<Map<String, Object>> listTodos(Authentication auth) {
        return authService.requireUser(auth.getName())
                .flatMap(u -> scheduleItemService.listForUser(u.getId()));
    }

    @PostMapping("/todos")
    public Mono<Map<String, Object>> createTodo(Authentication auth, @Valid @RequestBody ScheduleItemRequest req) {
        return authService.requireUser(auth.getName())
                .flatMap(u -> scheduleItemService.create(u, req))
                .map(item -> Map.of("ok", true, "item", scheduleItemService.toMap(item)));
    }

    @PutMapping("/todos/{id}")
    public Mono<Map<String, Object>> updateTodo(
            Authentication auth,
            @PathVariable Long id,
            @Valid @RequestBody ScheduleItemRequest req
    ) {
        return authService.requireUser(auth.getName())
                .flatMap(u -> scheduleItemService.update(u, id, req))
                .map(item -> Map.of("ok", true, "item", scheduleItemService.toMap(item)));
    }

    @DeleteMapping("/todos/{id}")
    public Mono<Map<String, Object>> deleteTodo(Authentication auth, @PathVariable Long id) {
        return authService.requireUser(auth.getName())
                .flatMap(u -> scheduleItemService.delete(u, id))
                .thenReturn(Map.of("ok", true));
    }

    @GetMapping("/course-schedule")
    public Mono<Map<String, Object>> getCourseSchedule(Authentication auth) {
        return authService.requireUser(auth.getName())
                .flatMap(u -> courseScheduleService.getForUser(u.getId()));
    }

    @PutMapping("/course-schedule")
    public Mono<Map<String, Object>> putCourseSchedule(
            Authentication auth,
            @Valid @RequestBody CourseScheduleRequest req
    ) {
        return authService.requireUser(auth.getName())
                .flatMap(u -> courseScheduleService.upsert(u, req))
                .map(item -> Map.of("ok", true, "item", courseScheduleService.toMap(item)));
    }
}
