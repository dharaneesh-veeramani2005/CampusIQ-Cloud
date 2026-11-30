package com.campusiq.service;

import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Bounded per-IP and per-email limiter for a single EC2 instance. Use a shared store when scaling out. */
@Component
public class LoginThrottle {
    private record Attempt(int count, Instant until) {}
    private final Map<String,Attempt> attempts = new HashMap<>();
    public synchronized void check(String key) {
        Instant now = Instant.now();
        attempts.entrySet().removeIf(e->e.getValue().until().isBefore(now));
        var a = attempts.get(key);
        if (a != null && a.count() >= (key.startsWith("ip:") ? 100 : 10) || a == null && attempts.size() >= 10000)
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Too many sign-in attempts. Try again after 15 minutes.");
        attempts.put(key,new Attempt(a==null?1:a.count()+1,a==null?now.plusSeconds(900):a.until()));
    }
    public synchronized void clear(String key) { attempts.remove(key); }
}
