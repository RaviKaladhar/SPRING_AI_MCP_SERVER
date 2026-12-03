package com.project.springAI.service;

import org.springframework.stereotype.Service;
import java.util.Arrays;
import java.util.List;

@Service
public class CricketService {
    
    public List<String> retrieveCricketHistory() {
        return Arrays.asList(
                "IPL 2024: Mumbai Indians defeated Delhi Capitals in final by 6 wickets",
                "T20 World Cup 2024: India won against Australia in semi-final",
                "Test Series 2024: England beat India in first test",
                "ODI Series 2024: Pakistan won against West Indies",
                "County Cricket 2024: Yorkshire won the championship",
                "Big Bash 2024: Melbourne Stars reached the finals",
                "CPL 2024: Barbados Royals won the tournament"
        );
    }
    
    public String getMostRecentMatch() {
        return "IPL 2024 Final: Mumbai Indians vs Delhi Capitals - MI won by 6 wickets";
    }
    
    public String getUpcomingMatches() {
        return "Upcoming: T20I Series starting next month, Test series in 2 weeks";
    }
}
