package com.studywithbobby;

import java.util.List;

public record History(List<ChatLine> lines, int remembered, int logged) {
}
