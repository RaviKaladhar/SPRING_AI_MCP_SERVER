package com.project.springAI;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import com.project.springAI.service.VideoIngestionMcpTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class SpringAiMcpServerApplication {

	@Bean
	ToolCallbackProvider videoTools(VideoIngestionMcpTools tools) {
		return MethodToolCallbackProvider.builder().toolObjects(tools).build();
	}

	public static void main(String[] args) {
		SpringApplication.run(SpringAiMcpServerApplication.class, args);
	}
}
