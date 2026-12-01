package com.leaveease.web;

import com.leaveease.service.LeaveService;
import com.leaveease.web.Dtos.ApplyLeave;
import com.leaveease.web.Dtos.Decision;
import com.leaveease.web.Dtos.LeaveDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/leaves")
public class LeaveController {

    private final LeaveService leaveService;
    private final CurrentUser currentUser;
    private final Clock clock;

    public LeaveController(LeaveService leaveService, CurrentUser currentUser, Clock clock) {
        this.leaveService = leaveService;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveDto apply(@RequestHeader(value = CurrentUser.HEADER, required = false) Long userId,
                          @Valid @RequestBody ApplyLeave body) {
        Long me = currentUser.resolve(userId).getId();
        return LeaveDto.of(leaveService.apply(me, body.type(), body.startDate(), body.endDate(), body.reason()));
    }

    @GetMapping("/mine")
    public List<LeaveDto> mine(@RequestHeader(value = CurrentUser.HEADER, required = false) Long userId) {
        return leaveService.myRequests(currentUser.resolve(userId).getId()).stream().map(LeaveDto::of).toList();
    }

    @GetMapping("/balance")
    public List<LeaveService.Balance> balance(@RequestHeader(value = CurrentUser.HEADER, required = false) Long userId,
                                              @RequestParam(required = false) Integer year) {
        int y = year != null ? year : LocalDate.now(clock).getYear();
        return leaveService.balances(currentUser.resolve(userId).getId(), y);
    }

    @PostMapping("/{id}/cancel")
    public LeaveDto cancel(@RequestHeader(value = CurrentUser.HEADER, required = false) Long userId,
                           @PathVariable Long id) {
        return LeaveDto.of(leaveService.cancel(currentUser.resolve(userId).getId(), id));
    }

    @GetMapping("/pending")
    public List<LeaveDto> pending(@RequestHeader(value = CurrentUser.HEADER, required = false) Long userId) {
        return leaveService.pendingForTeam(currentUser.requireManager(userId).getId()).stream()
                .map(LeaveDto::of).toList();
    }

    @PostMapping("/{id}/decision")
    public LeaveDto decide(@RequestHeader(value = CurrentUser.HEADER, required = false) Long userId,
                           @PathVariable Long id, @Valid @RequestBody Decision body) {
        Long manager = currentUser.requireManager(userId).getId();
        return LeaveDto.of(leaveService.decide(manager, id, body.decision(), body.comment()));
    }
}
