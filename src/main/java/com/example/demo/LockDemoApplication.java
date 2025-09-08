package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;


@SpringBootApplication
public class LockDemoApplication {
	public static void main(String[] args) {
		SpringApplication.run(LockDemoApplication.class, args);
	}


	// 백그라운드에서 트랜잭션을 유지하며 락을 보유하는 실행기
    @Bean
    public ThreadPoolTaskExecutor lockExecutor() {
        ThreadPoolTaskExecutor exec = new ThreadPoolTaskExecutor();
        exec.setCorePoolSize(4);
        exec.setMaxPoolSize(8);
        exec.setThreadNamePrefix("lock-holder-");
        exec.initialize();
        return exec;
    }
}