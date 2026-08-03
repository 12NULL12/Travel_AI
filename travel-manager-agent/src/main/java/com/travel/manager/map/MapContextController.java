package com.travel.manager.map;

import com.travel.manager.auth.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/map")
public class MapContextController {
    private final MapContextService mapContextService;
    private final String jsApiKey;
    private final String securityCode;

    public MapContextController(MapContextService mapContextService,
                                @Value("${amap.js-api-key:}") String jsApiKey,
                                @Value("${amap.js-security-code:}") String securityCode) {
        this.mapContextService = mapContextService;
        this.jsApiKey = jsApiKey;
        this.securityCode = securityCode;
    }

    @GetMapping("/context/{sessionId}")
    public MapContextService.MapDestinations context(@PathVariable String sessionId) {
        return mapContextService.detectDestinations(CurrentUser.id(), sessionId);
    }

    @GetMapping("/config")
    public Map<String, String> config() {
        return Map.of("key", jsApiKey, "securityCode", securityCode);
    }
}
