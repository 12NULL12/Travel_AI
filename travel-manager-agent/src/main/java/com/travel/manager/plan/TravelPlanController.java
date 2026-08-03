package com.travel.manager.plan;

import com.travel.manager.auth.CurrentUser;
import com.travel.manager.plan.TravelPlanModels.PlanSummary;
import com.travel.manager.plan.TravelPlanModels.PlanView;
import com.travel.manager.plan.TravelPlanModels.PreviewRequest;
import com.travel.manager.plan.TravelPlanModels.SaveRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/travel-plans")
public class TravelPlanController {
  private final TravelPlanService service;

  public TravelPlanController(TravelPlanService service) {
    this.service = service;
  }

  @PostMapping("/preview")
  public PlanView preview(@Valid @RequestBody PreviewRequest request) {
    return service.preview(CurrentUser.id(), request.sessionId());
  }

  @PostMapping
  public PlanView create(@Valid @RequestBody SaveRequest request) {
    return service.create(CurrentUser.id(), request);
  }

  @GetMapping
  public List<PlanSummary> list() {
    return service.list(CurrentUser.id());
  }

  @GetMapping("/{id}")
  public PlanView detail(@PathVariable Long id) {
    return service.detail(CurrentUser.id(), id);
  }

  @PutMapping("/{id}")
  public PlanView update(@PathVariable Long id, @Valid @RequestBody SaveRequest request) {
    return service.update(CurrentUser.id(), id, request);
  }

  @DeleteMapping("/{id}")
  public void delete(@PathVariable Long id) {
    service.delete(CurrentUser.id(), id);
  }
}
