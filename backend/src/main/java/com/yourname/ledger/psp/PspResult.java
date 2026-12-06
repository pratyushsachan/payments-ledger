package com.yourname.ledger.psp;

public record PspResult(Status status, String pspRef) {
    public enum Status { SUCCESS, TIMEOUT, FAILED }
}