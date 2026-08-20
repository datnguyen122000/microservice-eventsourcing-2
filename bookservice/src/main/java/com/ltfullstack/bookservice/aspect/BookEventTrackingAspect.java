package com.ltfullstack.bookservice.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ltfullstack.bookservice.command.data.Book;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Aspect
@Component
public class BookEventTrackingAspect {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @AfterReturning("@annotation(trackBookEvent)")
    public void trackBookEvent(JoinPoint joinPoint, TrackBookEvent trackBookEvent) throws Throwable {
        Object[] args = joinPoint.getArgs();
        String status = trackBookEvent.status();

        if (args.length == 0) return;

        Object arg = args[0];
        String bookId = null;
        String bookName = null;
        String bookAuthor = null;

        if (arg instanceof Book) {
            Book book = (Book) arg;
            bookId = book.getId();
            bookName = book.getName();
            bookAuthor = book.getAuthor();
        } else if (arg.getClass().getSimpleName().contains("Event")) {
            try {
                bookId = (String) arg.getClass().getMethod("getId").invoke(arg);
                bookName = (String) arg.getClass().getMethod("getName").invoke(arg);
                bookAuthor = (String) arg.getClass().getMethod("getAuthor").invoke(arg);
            } catch (Exception e) {
                System.out.println("⚠️ Could not extract book data from event: " + e.getMessage());
                return;
            }
        }

        if (bookId != null && bookName != null) {
            Map<String, Object> event = new HashMap<>();
            event.put("bookId", bookId);
            event.put("bookName", bookName);
            event.put("bookAuthor", bookAuthor);
            event.put("status", status);
            event.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

            String eventJson = objectMapper.writeValueAsString(event);
            String key = "book:events:" + bookId;
            redisTemplate.opsForValue().set(key, eventJson);
            redisTemplate.opsForList().rightPush("book:events:all", eventJson);

            System.out.println("📌 [Book Event Tracked] " + status + " - " + bookName + " (ID: " + bookId + ")");
            System.out.println("   🔴 Saved to Redis: " + key);
        }
    }
}
