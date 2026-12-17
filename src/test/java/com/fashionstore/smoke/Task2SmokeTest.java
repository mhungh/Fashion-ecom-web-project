package com.fashionstore.smoke;
import org.junit.jupiter.api.Test;

class Task2SmokeTest {
    @Test void configuration() { Task2Smoke.configuration(); }
    @Test void transaction() { Task2Smoke.transaction(); }
    @Test void passwords() { Task2Smoke.passwords(); }
}
