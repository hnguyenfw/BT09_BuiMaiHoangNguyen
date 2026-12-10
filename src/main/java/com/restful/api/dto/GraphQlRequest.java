package com.restful.api.dto;

import java.util.Map;

/**
 * DTO hứng payload truy vấn GraphQL chuẩn qua HTTP POST / GET.
 */
public class GraphQlRequest {

    private String query;
    private String operationName;
    private Map<String, Object> variables;

    public GraphQlRequest() {
    }

    public GraphQlRequest(String query) {
        this.query = query;
    }

    public GraphQlRequest(String query, String operationName, Map<String, Object> variables) {
        this.query = query;
        this.operationName = operationName;
        this.variables = variables;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public String getOperationName() {
        return operationName;
    }

    public void setOperationName(String operationName) {
        this.operationName = operationName;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public void setVariables(Map<String, Object> variables) {
        this.variables = variables;
    }
}
