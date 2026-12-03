package com.pocketmedia.app;

import com.pocketmedia.app.media.ZipEngine;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class ZipEngineTest {

    @Test
    public void testSanitizeEntryName_RemovesPathTraversal() {
        String input = "../../../etc/passwd";
        String clean = ZipEngine.sanitizeEntryName(input);
        assertFalse(clean.contains(".."));
    }

    @Test
    public void testSanitizeEntryName_CleansIllegalCharacters() {
        String input = "My:Vacation*Photo<1>.jpg";
        String clean = ZipEngine.sanitizeEntryName(input);
        assertEquals("My_Vacation_Photo_1_.jpg", clean);
    }

    @Test
    public void testSanitizeEntryName_HandlesNullAndEmpty() {
        assertEquals("unnamed_file", ZipEngine.sanitizeEntryName(null));
        assertEquals("unnamed_file", ZipEngine.sanitizeEntryName("   "));
    }
}
