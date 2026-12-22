package com.ss.android.ugc.aweme.feed.model;

public final class SignalFixture {
    public int sent;
    public void sendTypingIndicator() { sent++; }
    public void sendReadReceipt() { sent++; }
    public void reportStoryView() { sent++; }
    public void reportProfileView() { sent++; }
    public void reportOnlineStatus() { sent++; }
    public void sendMessage() { sent++; }
    public android.media.PlaybackParams longPress(android.media.PlaybackParams params) {
        return params.setSpeed(2f);
    }
}
