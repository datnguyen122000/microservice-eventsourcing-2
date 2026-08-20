package com.ltfullstack.bookservice.query.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/v1/book-events")
public class BookEventController {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    // Xem tất cả events của 1 book
    @GetMapping("/{bookId}")
    public Map<String, Object> getBookEvent(@PathVariable String bookId) {
        String key = "book:events:" + bookId;
        String eventJson = redisTemplate.opsForValue().get(key);

        Map<String, Object> response = new HashMap<>();
        if (eventJson != null) {
            response.put("status", "✅ Found");
            response.put("bookId", bookId);
            response.put("event", eventJson);
        } else {
            response.put("status", "❌ No event found");
            response.put("bookId", bookId);
        }
        return response;
    }

    // Xem tất cả events (danh sách)
    @GetMapping
    public Map<String, Object> getAllBookEvents() {
        List<String> events = redisTemplate.opsForList().range("book:events:all", 0, -1);

        Map<String, Object> response = new HashMap<>();
        response.put("status", "✅ All book events");
        response.put("totalEvents", events != null ? events.size() : 0);
        response.put("events", events != null ? events : new ArrayList<>());
        return response;
    }

    // Xóa events của 1 book
    @DeleteMapping("/{bookId}")
    public Map<String, String> deleteBookEvent(@PathVariable String bookId) {
        String key = "book:events:" + bookId;
        Boolean deleted = redisTemplate.delete(key);

        Map<String, String> response = new HashMap<>();
        if (deleted != null && deleted) {
            response.put("status", "✅ Deleted");
            response.put("bookId", bookId);
        } else {
            response.put("status", "⚠️ Key not found");
            response.put("bookId", bookId);
        }
        return response;
    }

    // Xóa tất cả events
    @DeleteMapping
    public Map<String, String> deleteAllBookEvents() {
        Set<String> keys = redisTemplate.keys("book:events:*");
        Long deleted = redisTemplate.delete(keys);

        Map<String, String> response = new HashMap<>();
        response.put("status", "✅ Deleted all events");
        response.put("deletedCount", deleted != null ? deleted.toString() : "0");
        return response;
    }
}
