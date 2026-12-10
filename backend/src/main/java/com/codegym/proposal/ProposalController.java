package com.codegym.proposal;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.codegym.proposal.ProposalDtos.ProposalResponse;

/** Coda delle proposte del coach. Riservata all'admin (vedi SecurityConfig). */
@RestController
@RequestMapping("/api/proposals")
public class ProposalController {

    private final ProposalService service;

    public ProposalController(ProposalService service) {
        this.service = service;
    }

    /** Proposte per stato; senza parametro restituisce tutte. */
    @GetMapping
    public List<ProposalResponse> list(@RequestParam(required = false) ProposalStatus status) {
        return service.list(status);
    }

    @PostMapping("/{id}/approve")
    public ProposalResponse approve(@PathVariable Long id) {
        return service.approve(id);
    }

    @PostMapping("/{id}/reject")
    public ProposalResponse reject(@PathVariable Long id) {
        return service.reject(id);
    }
}
