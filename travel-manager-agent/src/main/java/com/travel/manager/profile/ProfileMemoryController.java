package com.travel.manager.profile;

import com.travel.manager.auth.CurrentUser;
import com.travel.manager.profile.ProfileMemoryModels.Category;
import com.travel.manager.profile.ProfileMemoryModels.ExtractionResult;
import com.travel.manager.profile.ProfileMemoryModels.MemoryView;
import com.travel.manager.profile.ProfileMemoryModels.PageResult;
import com.travel.manager.profile.ProfileMemoryModels.SaveRequest;
import com.travel.manager.profile.ProfileMemoryModels.SearchItem;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/profile/memories")
public class ProfileMemoryController {
    private final ProfileMemoryService service;
    public ProfileMemoryController(ProfileMemoryService service) { this.service = service; }

    @PostMapping public MemoryView create(@Valid @RequestBody SaveRequest request) { return service.create(CurrentUser.id(), request); }
    @GetMapping public PageResult list(@RequestParam(required = false) Category category,
                                      @RequestParam(defaultValue = "") String key,
                                      @RequestParam(defaultValue = "") String keyword,
                                      @RequestParam(defaultValue = "1") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return service.list(CurrentUser.id(), category, key, keyword, page, size);
    }
    @GetMapping("/search") public List<SearchItem> search(@RequestParam(defaultValue = "") String q,
                                                          @RequestParam(defaultValue = "10") int size) {
        return service.search(CurrentUser.id(), q, size);
    }
    @GetMapping("/{id}") public MemoryView detail(@PathVariable String id) { return service.detail(CurrentUser.id(), id); }
    @PutMapping("/{id}") public MemoryView update(@PathVariable String id, @Valid @RequestBody SaveRequest request) { return service.update(CurrentUser.id(), id, request); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable String id) { service.delete(CurrentUser.id(), id); return ResponseEntity.noContent().build(); }
    @PostMapping("/extract/{sessionId}") public ExtractionResult extract(@PathVariable String sessionId) { return service.extract(CurrentUser.id(), sessionId); }
}
