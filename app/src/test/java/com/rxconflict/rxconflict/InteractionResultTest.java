package com.rxconflict.rxconflict;

import com.google.gson.Gson;
import com.rxconflict.rxconflict.helpers.InteractionResult;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class InteractionResultTest {
    private final Gson gson = new Gson();

    @Test
    public void incompleteResponseDoesNotBecomeAZeroResult() {
        assertFalse(gson.fromJson("{}", InteractionResult.class).isValid());
        InteractionResult result = gson.fromJson("{\"total_medicines\":2,\"total_pairs_checked\":0,"
                + "\"total_interactions_found\":0,\"pairs\":[]}", InteractionResult.class);
        assertTrue(result.isValid());
        result.totalPairsChecked = 1;
        assertFalse(result.isValid());
    }

    @Test
    public void listedPairStillCountsWhenLevelIsUnknown() {
        InteractionResult result = gson.fromJson("{\"total_medicines\":2,\"total_pairs_checked\":1,"
                + "\"total_interactions_found\":1,\"pairs\":[{\"a\":{},\"b\":{},"
                + "\"status\":\"listed\",\"interaction_level\":null}]}", InteractionResult.class);
        assertTrue(result.isValid());
        result.totalInteractionsFound = 0;
        assertFalse(result.isValid());
    }
}
