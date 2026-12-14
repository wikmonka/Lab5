package com.example.lab5

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameScoreTest {
    @Test fun ballRadiusIsTenPercentOfLongerSide() {
        for (board in listOf(Board(2400, 1080), Board(1080, 2400))) {
            assertEquals(240f, board.radius, 0.001f)
            assertEquals(board.width / 2f, board.limitX + board.radius, 0.001f)
            assertEquals(board.height / 2f, board.limitY + board.radius, 0.001f)
        }
    }

    @Test fun onlyPositiveMultiplesOfTenEarnCelebrations() {
        val score = GameScore()
        assertEquals(0, score.hits)
        val awards = (1..31).filter { score.hit() }
        assertEquals(listOf(10, 20, 30), awards)
        assertEquals(31, score.hits)
        assertEquals(0, GameScore().hits)
    }

    @Test fun laterCelebrationsWaitForThePreviousRecording() {
        var starts = 0
        val queue = CelebrationQueue { starts++ }
        repeat(3) { queue.enqueue() }
        assertEquals(1, starts)
        queue.completed()
        assertEquals(2, starts)
        queue.completed()
        assertEquals(3, starts)
        assertTrue(queue.playing)
        queue.completed()
        assertFalse(queue.playing)
        assertEquals(3, starts)
    }

    @Test fun celebrationsMuteAllHitsButKeepTheScoreAndNextReward() {
        val score = GameScore()
        var starts = 0
        val queue = CelebrationQueue { starts++ }
        repeat(10) { assertFalse(queue.consumeHit(score.hit())) }
        queue.enqueue()
        repeat(10) { assertTrue(queue.consumeHit(score.hit())) }
        assertEquals(20, score.hits)
        assertEquals(1, starts)
        queue.completed()
        assertEquals(2, starts)
        assertTrue(queue.consumeHit(score.hit()))
        queue.completed()
        assertFalse(queue.consumeHit(score.hit()))
        assertEquals(22, score.hits)
    }

    @Test fun counterMovesBeforeContactAndIsSafeInOppositeCorner() {
        val board = Board(2000, 1000)
        fun nearTop(ball: BallPosition) = board.nearCounter(ball, 40, 40, 240, 160, 40f)
        fun nearBottom(ball: BallPosition) = board.nearCounter(ball, 1760, 840, 1960, 960, 40f)
        assertFalse(nearTop(BallPosition(0f, 0f)))
        val approaching = BallPosition(-0.74f, 0.95f)
        assertTrue(nearTop(approaching))
        assertFalse(nearBottom(approaching))
        val opposite = BallPosition(1f, -1f)
        assertTrue(nearBottom(opposite))
        assertFalse(nearTop(opposite))
    }
}
