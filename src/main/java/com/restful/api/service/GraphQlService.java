package com.restful.api.service;

import com.restful.api.dto.GraphQlRequest;
import java.util.Map;

/**
 * Dịch vụ thực thi truy vấn và biến đổi dữ liệu GraphQL.
 */
public interface GraphQlService {

    Map<String, Object> execute(GraphQlRequest request);
}
