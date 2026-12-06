package com.beem.TastyMap.rag.data.response;

import java.util.Collections;
import java.util.List;

public record AiChatMessagesPageResponse(
        List<AiChatMessageResponse> messages,
        boolean hasMore,
        Long nextBeforeId
) {
    private static final AiChatMessagesPageResponse EMPTY =
            new AiChatMessagesPageResponse(List.of(), false, null);

    public static AiChatMessagesPageResponse empty() {
        return EMPTY;
    }
}