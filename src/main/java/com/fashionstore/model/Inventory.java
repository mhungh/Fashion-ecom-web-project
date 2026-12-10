package com.fashionstore.model;

import java.time.OffsetDateTime;

public record Inventory(long id, String name, OffsetDateTime createdAt) {}
