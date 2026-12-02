package com.example.vibrolistner.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationMatchUseCaseTest {

    private val useCase = NotificationMatchUseCase()

    @Test
    fun `matchesText returns true when keyword matches ignoring case`() {
        val result = useCase.matchesText(
            searchText = "org.telegram.messenger Urgent deployment needed",
            keywords = listOf("urgent", "alert"),
        )
        assertTrue(result)
    }

    @Test
    fun `matchesText returns false when no keyword matches`() {
        val result = useCase.matchesText(
            searchText = "org.telegram.messenger Hello there",
            keywords = listOf("urgent", "alert"),
        )
        assertFalse(result)
    }

    @Test
    fun `matchesText returns false when keywords or searchText are empty`() {
        assertFalse(useCase.matchesText("some text", emptyList()))
        assertFalse(useCase.matchesText("   ", listOf("text")))
    }
}
