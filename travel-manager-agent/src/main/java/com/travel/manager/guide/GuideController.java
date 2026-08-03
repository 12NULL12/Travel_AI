package com.travel.manager.guide;

import com.travel.manager.auth.CurrentUser;
import com.travel.manager.guide.GuideModels.GuideDetail;
import com.travel.manager.guide.GuideModels.PageResult;
import com.travel.manager.guide.GuideModels.SaveRequest;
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

@RestController
@RequestMapping("/api/guides")
public class GuideController {
    private final GuideService service;
    public GuideController(GuideService service) { this.service = service; }

    @GetMapping("/search")
    public PageResult search(@RequestParam(defaultValue = "") String keyword,
                             @RequestParam(defaultValue = "") String destination,
                             @RequestParam(required = false) Integer days,
                             @RequestParam(defaultValue = "") String tags,
                             @RequestParam(defaultValue = "relevance") String sort,
                             @RequestParam(defaultValue = "1") int page,
                             @RequestParam(defaultValue = "10") int size) {
        return service.search(CurrentUser.id(), keyword, destination, days, tags, sort, page, size);
    }
    @GetMapping("/{id}") public GuideDetail detail(@PathVariable Long id) { return service.detail(CurrentUser.id(), id); }
    @PostMapping public GuideDetail create(@Valid @RequestBody SaveRequest request) { return service.create(CurrentUser.id(), request); }
    @PutMapping("/{id}") public GuideDetail update(@PathVariable Long id, @Valid @RequestBody SaveRequest request) { return service.update(CurrentUser.id(), id, request); }
    @PostMapping("/{id}/publish") public GuideDetail publish(@PathVariable Long id) { return service.publish(CurrentUser.id(), id); }
    @GetMapping("/mine") public PageResult mine(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) { return service.mine(CurrentUser.id(), page, size); }
    @GetMapping("/favorites") public PageResult favorites(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) { return service.favorites(CurrentUser.id(), page, size); }
    @PostMapping("/{id}/favorite") public ResponseEntity<Void> favorite(@PathVariable Long id) { service.favorite(CurrentUser.id(), id); return ResponseEntity.noContent().build(); }
    @DeleteMapping("/{id}/favorite") public ResponseEntity<Void> unfavorite(@PathVariable Long id) { service.unfavorite(CurrentUser.id(), id); return ResponseEntity.noContent().build(); }
}
