package com.ETU001979.madapay_rafidinjanahary_emmanuel.test;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test")
public class TestController {

    @GetMapping
    public ResponseEntity<?> testNull(){

        throw new NullPointerException("détail interne secret : base indisponible");
    }
}
