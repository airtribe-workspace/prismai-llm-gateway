package com.prismai.gateway;
import com.prismai.gateway.service.PromptClassifier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PromptClassifierTest {
    private final PromptClassifier classifier=new PromptClassifier();
    @Test void shortProofIsSmart(){assertEquals("smart",classifier.classify("Prove that square root of 2 is irrational").tier());}
    @Test void longRosterLookupIsFast(){assertEquals("fast",classifier.classify("Long roster with many names. Who is on call this Thursday?").tier());}
}
