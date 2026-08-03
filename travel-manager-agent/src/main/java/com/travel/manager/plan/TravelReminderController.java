package com.travel.manager.plan;

import com.travel.manager.auth.CurrentUser;
import com.travel.manager.plan.TravelReminderModels.ReminderResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/travel-reminders")
public class TravelReminderController {
  private final TravelReminderService service;

  public TravelReminderController(TravelReminderService service) {
    this.service = service;
  }

  @PostMapping("/claim")
  public ReminderResponse claim() {
    return service.claim(CurrentUser.id());
  }
}
