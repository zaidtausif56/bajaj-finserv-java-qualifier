package com.bajaj.service;

import com.bajaj.model.SolutionRequest;
import com.bajaj.model.WebhookRequest;
import com.bajaj.model.WebhookResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
@Slf4j
public class WebhookService {

    private final WebClient webClient;

    @Value("${user.name}")
    private String userName;

    @Value("${user.regNo}")
    private String userRegNo;

    @Value("${user.email}")
    private String userEmail;

    @Value("${api.generate.webhook.url}")
    private String generateWebhookUrl;

    @Value("${api.submit.solution.url}")
    private String submitSolutionUrl;

    private final SqlSolutionService sqlSolutionService;

    public WebhookService(SqlSolutionService sqlSolutionService) {
        this.webClient = WebClient.builder().build();
        this.sqlSolutionService = sqlSolutionService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void executeOnStartup() {
        log.info("Application started. Initiating webhook generation...");
        try {
            WebhookResponse webhookResponse = generateWebhook();

            if (webhookResponse != null) {
                log.info("Webhook generated successfully");
                log.info("Webhook URL: {}", webhookResponse.getWebhook());
                log.info("Access Token received");
 
                String sqlQuery = sqlSolutionService.getSqlSolution(userRegNo);
                log.info("SQL Query prepared: {}", sqlQuery);

                submitSolution(webhookResponse.getAccessToken(), sqlQuery);
            } else {
                log.error("Failed to generate webhook. Response is null.");
            }
        } catch (Exception e) {
            log.error("Error during webhook flow execution", e);
        }
    }

    /**
     * Sends POST request to generate webhook
     */
    private WebhookResponse generateWebhook() {
        log.info("Sending POST request to generate webhook...");

        WebhookRequest request = new WebhookRequest(userName, userRegNo, userEmail);

        try {
            WebhookResponse response = webClient.post()
                    .uri(generateWebhookUrl)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(WebhookResponse.class)
                    .block();

            return response;
        } catch (Exception e) {
            log.error("Error generating webhook", e);
            throw new RuntimeException("Failed to generate webhook", e);
        }
    }

    /**
     * Submit the SQL solution to the webhook URL with JWT authentication
     */
    private void submitSolution(String accessToken, String sqlQuery) {
        log.info("Submitting solution to webhook...");

        SolutionRequest solutionRequest = new SolutionRequest(sqlQuery);

        try {
            String response = webClient.post()
                    .uri(submitSolutionUrl)
                    .header(HttpHeaders.AUTHORIZATION, accessToken)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .bodyValue(solutionRequest)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            log.info("Solution submitted successfully!");
            log.info("Response: {}", response);
        } catch (Exception e) {
            log.error("Error submitting solution", e);
            throw new RuntimeException("Failed to submit solution", e);
        }
    }
}
