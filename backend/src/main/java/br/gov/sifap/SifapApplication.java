package br.gov.sifap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * SIFAP 2.0 Backend entry point — Modular Monolith.
 * Package: br.gov.sifap (root for all bounded contexts).
 */
@SpringBootApplication
public class SifapApplication {
    public static void main(String[] args) {
        SpringApplication.run(SifapApplication.class, args);
    }
}
