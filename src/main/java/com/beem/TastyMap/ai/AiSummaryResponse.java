package com.beem.TastyMap.ai;

public record AiSummaryResponse(
        AiSummaryStatus status,
        String summaryText
) {
    public static AiSummaryResponse ready(String text) {
        return new AiSummaryResponse(AiSummaryStatus.READY, text);
    }
    public static AiSummaryResponse processing() {
        return new AiSummaryResponse(AiSummaryStatus.PROCESSING, null);
    }
    public static AiSummaryResponse insufficientData() {
        return new AiSummaryResponse(AiSummaryStatus.INSUFFICIENT_DATA, null);
    }
}