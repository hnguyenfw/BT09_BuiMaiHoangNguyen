package com.restful.api.controller;

import com.restful.api.dto.GraphQlRequest;
import com.restful.api.service.GraphQlService;
import java.util.Collections;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP Endpoint thực thi các truy vấn và biến đổi GraphQL (/graphql).
 */
@RestController
@RequestMapping("/graphql")
public class GraphQlController {

    private final GraphQlService graphQlService;

    @Autowired
    public GraphQlController(GraphQlService graphQlService) {
        this.graphQlService = graphQlService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> executePost(@RequestBody GraphQlRequest request) {
        if (request == null || request.getQuery() == null || request.getQuery().isBlank()) {
            return ResponseEntity.badRequest().body(graphQlService.execute(request));
        }
        return ResponseEntity.ok(graphQlService.execute(request));
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> executeGet(
            @RequestParam("query") String query,
            @RequestParam(value = "operationName", required = false) String operationName) {
        GraphQlRequest request = new GraphQlRequest(query, operationName, Collections.emptyMap());
        if (query == null || query.isBlank()) {
            return ResponseEntity.badRequest().body(graphQlService.execute(request));
        }
        return ResponseEntity.ok(graphQlService.execute(request));
    }
}
