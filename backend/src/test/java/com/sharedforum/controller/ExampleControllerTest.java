package com.sharedforum.controller;

import com.sharedforum.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 示例接口冒烟测试，不加载 Spring 容器和数据库。
 */
class ExampleControllerTest {

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new ExampleController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void pingShouldReturnUnifiedResult() throws Exception {
        mockMvc.perform(get("/api/example/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("success"))
                .andExpect(jsonPath("$.data").value("ok"));
    }
}
