package com.example

import com.example.domain.bst.BstEngine
import com.example.domain.bst.TraversalOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BstEngineTest {

    @Test
    fun `insert into empty tree creates root and subsequent inserts preserve BST property`() {
        val values = listOf(50, 28, 72, 16, 42, 64, 90)
        val root = BstEngine.buildFromValues(values)

        assertNotNull(root)
        assertEquals(50, root?.value)
        assertEquals(7, BstEngine.countNodes(root))
        assertEquals(3, BstEngine.height(root))

        val duplicateResult = BstEngine.insert(root, 42)
        assertFalse(duplicateResult.success)
        assertEquals(7, BstEngine.countNodes(duplicateResult.root))

        val insertNew = BstEngine.insert(root, 35)
        assertTrue(insertNew.success)
        assertEquals(8, BstEngine.countNodes(insertNew.root))
        assertEquals(listOf(50, 28, 42, 35), insertNew.visitedOrder)
    }

    @Test
    fun `search returns exact path and success flag`() {
        val root = BstEngine.buildFromValues(listOf(50, 28, 72, 16, 42, 64, 90))

        val found = BstEngine.search(root, 64)
        assertTrue(found.success)
        assertEquals(listOf(50, 72, 64), found.visitedOrder)
        assertEquals(3, found.comparisons)

        val missing = BstEngine.search(root, 33)
        assertFalse(missing.success)
        assertEquals(listOf(50, 28, 42), missing.visitedOrder)
    }

    @Test
    fun `traversals produce exact inorder, preorder, and postorder sequences`() {
        val root = BstEngine.buildFromValues(listOf(50, 28, 72, 16, 42, 64, 90))

        val inorder = BstEngine.traverse(root, TraversalOrder.INORDER)
        assertEquals(listOf(16, 28, 42, 50, 64, 72, 90), inorder.visitedOrder)

        val preorder = BstEngine.traverse(root, TraversalOrder.PREORDER)
        assertEquals(listOf(50, 28, 16, 42, 72, 64, 90), preorder.visitedOrder)

        val postorder = BstEngine.traverse(root, TraversalOrder.POSTORDER)
        assertEquals(listOf(16, 42, 28, 64, 90, 72, 50), postorder.visitedOrder)
    }

    @Test
    fun `expectedInsertTarget and layout handle balanced and empty trees`() {
        val emptyLayout = BstEngine.computeLayout(null)
        assertEquals(0, emptyLayout.nodeCount)
        assertNull(BstEngine.expectedInsertTarget(null, 10))

        val root = BstEngine.buildFromValues(listOf(50, 28, 72))
        assertEquals(28 to true, BstEngine.expectedInsertTarget(root, 12))
        assertEquals(72 to false, BstEngine.expectedInsertTarget(root, 99))

        val layout = BstEngine.computeLayout(root)
        assertEquals(3, layout.nodeCount)
        assertEquals(2, layout.edges.size)
        assertEquals(4, layout.ghostSlots.size)
    }

    @Test
    fun `dense 25-node tree builds cleanly and analytics reports exact bounds`() {
        val values = (1..25).map { it * 10 }.shuffled()
        val root = BstEngine.buildFromValues(values)
        assertNotNull(root)

        val analytics = BstEngine.analyze(root)
        assertEquals(25, analytics.nodeCount)
        assertEquals(10, analytics.minValue)
        assertEquals(250, analytics.maxValue)
        assertEquals((1..25).map { it * 10 }, analytics.inorder)

        val layout = BstEngine.computeLayout(root)
        assertEquals(25, layout.nodeCount)
        assertEquals(24, layout.edges.size)
    }

    @Test
    fun `lesson stages catalog contains valid sequential examples`() {
        val stages = com.example.domain.bst.BstLessonsCatalog.stages
        assertEquals(6, stages.size)
        for (stage in stages) {
            assertTrue(stage.steps.isNotEmpty())
            assertTrue(stage.sampleValues.isNotEmpty())
            val root = BstEngine.buildFromValues(stage.sampleValues)
            assertNotNull(root)
        }
    }
}
