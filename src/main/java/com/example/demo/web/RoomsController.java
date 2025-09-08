package com.example.demo.web;

import com.example.demo.domain.Room;
import com.example.demo.repo.RoomRepository;
import com.example.demo.service.LockOrchestrator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class RoomsController {
	private final RoomRepository roomRepository;
	private final LockOrchestrator orchestrator;

	@GetMapping({"/", "/rooms"})
	public String list(Model model) {
		List<Room> rooms = roomRepository.findAll();
		Map<Long, ?> active = orchestrator.getActiveSessions();
		model.addAttribute("rooms", rooms);
		model.addAttribute("active", active);
		return "rooms/list";
	}

	@GetMapping("/rooms/{id}/enter")
	public String enter(@PathVariable Long id, Model model) {
		var result = orchestrator.enter(id, null); // 기본 30초
		model.addAttribute("roomId", id);
		model.addAttribute("token", result.token());
		model.addAttribute("expireAt", result.expireAtMillis());
		model.addAttribute("holdSeconds", result.holdSeconds());
		return "rooms/enter";
	}

	@PostMapping("/rooms/{id}/confirm")
	public String confirm(@PathVariable Long id,
			@RequestParam String token,
			RedirectAttributes ra) {
		orchestrator.confirm(token);
		ra.addFlashAttribute("msg", "예약이 확정되었습니다.");
		return "redirect:/rooms";
	}

	@PostMapping("/rooms/{id}/cancel")
	public String cancel(@PathVariable Long id,
			@RequestParam String token,
			RedirectAttributes ra) {
		orchestrator.cancel(token);
		ra.addFlashAttribute("msg", "예약을 취소했습니다.");
		return "redirect:/rooms";
	}
}
