package com.studywithbobby;

import java.time.LocalDate;

public record Homework(int id, String title, LocalDate due, boolean handedIn) {
}
