package com.goodeal.service;

import com.goodeal.dto.PriceResultDto;
import com.goodeal.dto.SearchResponseDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Verifies the Gemini cache is keyed on the user message, not on live scraped data. */
class ChatServiceCacheTest {

    private static SearchResponseDto resultsWithPrice(int price) {
        var item = PriceResultDto.builder()
                .productName("iPhone 15").brand("Apple").storeName("Amazon")
                .price(BigDecimal.valueOf(price)).build();
        return SearchResponseDto.builder().query("iphone 15").totalResults(1).results(List.of(item)).build();
    }

    @Test
    void identicalMessagesWithDifferentLiveData_causeOneGeminiCall() {
        SearchService searchService = mock(SearchService.class);
        when(searchService.search(anyString()))
                .thenReturn(resultsWithPrice(65000))
                .thenReturn(resultsWithPrice(61999));

        RestTemplate restTemplate = mock(RestTemplate.class);
        Map<String, Object> geminiBody = Map.of("candidates", List.of(Map.of("content",
                Map.of("parts", List.of(Map.of("text", "{\"reply\":\"Here you go!\"}"))))));
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class)))
                .thenReturn(ResponseEntity.ok(geminiBody));

        ChatService service = new ChatService(searchService, restTemplate);

        service.chat("iPhone 15");
        service.chat("  iphone   15 ");

        verify(searchService, times(2)).search(anyString());
        verify(restTemplate, times(1)).postForEntity(anyString(), any(), eq(Map.class));
    }
}
