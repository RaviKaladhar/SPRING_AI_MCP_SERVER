package com.project.springAI.service;

import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class DateTimeService {
    private static final DateTimeFormatter ISO_DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter ISO_DATETIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    
    public String getCurrentDate() {
        return LocalDate.now().format(ISO_DATE_FORMATTER);
    }
    
    public String getCurrentTime() {
        return LocalDateTime.now().format(ISO_DATETIME_FORMATTER);
    }
    
    public String getCurrentYear() {
        return String.valueOf(LocalDate.now().getYear());
    }
    
    public String getCurrentMonth() {
        return String.valueOf(LocalDate.now().getMonthValue());
    }
    
    public String getCurrentDayOfWeek() {
        return LocalDate.now().getDayOfWeek().toString();
    }
}
