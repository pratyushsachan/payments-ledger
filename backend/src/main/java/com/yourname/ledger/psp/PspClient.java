package com.yourname.ledger.psp;

public interface PspClient {
    PspResult charge(String pspRef, long amountMinor, String currency);
}