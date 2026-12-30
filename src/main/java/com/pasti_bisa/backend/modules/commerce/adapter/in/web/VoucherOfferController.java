package com.pasti_bisa.backend.modules.commerce.adapter.in.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.pasti_bisa.backend.modules.commerce.application.VoucherOfferService;
import com.pasti_bisa.backend.modules.commerce.application.dto.VoucherDtos.VoucherOffersResponse;

@RestController
@RequestMapping("/api/v1/users/current/voucher-offers")
@PreAuthorize("hasRole('CUSTOMER')")
public class VoucherOfferController {
    private final VoucherOfferService service;

    public VoucherOfferController(VoucherOfferService service) {
        this.service = service;
    }

    @GetMapping
    public VoucherOffersResponse offers(Authentication auth) {
        return service.offers(auth.getName());
    }
}
