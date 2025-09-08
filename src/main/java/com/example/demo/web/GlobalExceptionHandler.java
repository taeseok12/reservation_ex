package com.example.demo.web;

import com.example.demo.service.RoomLockedException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

@ControllerAdvice
public class GlobalExceptionHandler {
	@ResponseStatus(HttpStatus.LOCKED) // 423
	@ExceptionHandler(RoomLockedException.class)
	public String handleLocked(RoomLockedException ex, Model model) {
		model.addAttribute("message", ex.getMessage());
		return "error/locked";
	}
}
