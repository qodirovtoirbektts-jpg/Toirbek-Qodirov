package com.example

import com.example.domain.bst.BstEngine
import com.example.domain.bst.TraversalOrder
import com.example.domain.quest.QuestCatalog
import com.example.domain.quest.QuestMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestCatalogTest {

    @Test
    fun `all built-in quests have valid solvable trees and targets`() {
        for (quest in QuestCatalog.builtInQuests) {
            val root = BstEngine.buildFromValues(quest.initialValues)
            assertNotNull("Root should not be null for ${quest.id}", root)

            when (quest.mode) {
                QuestMode.SEARCH -> {
                    val searchRes = BstEngine.search(root, quest.targetValue)
                    assertTrue("Target ${quest.targetValue} must exist in ${quest.id}", searchRes.success)
                    assertEquals(searchRes.visitedOrder, QuestCatalog.expectedSearchPath(quest.initialValues, quest.targetValue))
                }
                QuestMode.INSERT -> {
                    val targetSlot = BstEngine.expectedInsertTarget(root, quest.targetValue)
                    assertNotNull("Insert target must have valid slot in ${quest.id}", targetSlot)
                }
                QuestMode.INORDER -> {
                    val order = BstEngine.traverse(root, TraversalOrder.INORDER).visitedOrder
                    assertEquals(quest.initialValues.sorted(), order)
                }
                QuestMode.PREORDER -> {
                    val order = BstEngine.traverse(root, TraversalOrder.PREORDER).visitedOrder
                    assertEquals(quest.initialValues.size, order.size)
                    assertEquals(root?.value, order.first())
                }
                QuestMode.POSTORDER -> {
                    val order = BstEngine.traverse(root, TraversalOrder.POSTORDER).visitedOrder
                    assertEquals(quest.initialValues.size, order.size)
                    assertEquals(root?.value, order.last())
                }
            }
        }
    }
}
