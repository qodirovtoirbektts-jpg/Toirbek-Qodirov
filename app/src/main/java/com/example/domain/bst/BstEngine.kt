package com.example.domain.bst

enum class TraversalOrder(val labelUz: String, val adventureTitleUz: String, val ruleDescriptionUz: String) {
    INORDER(
        labelUz = "Inorder",
        adventureTitleUz = "Tartiblash Marshruti",
        ruleDescriptionUz = "Chap → Ildiz → O‘ng (kichikdan kattaga saralangan xazinalar)"
    ),
    PREORDER(
        labelUz = "Preorder",
        adventureTitleUz = "Xarita Chizish Marshruti",
        ruleDescriptionUz = "Ildiz → Chap → O‘ng (daraxtni nusxalash tartibi)"
    ),
    POSTORDER(
        labelUz = "Postorder",
        adventureTitleUz = "Orollarni Yopish Marshruti",
        ruleDescriptionUz = "Chap → O‘ng → Ildiz (pastdan yuqoriga tozalash)"
    )
}

data class BstNode(
    val value: Int,
    val left: BstNode? = null,
    val right: BstNode? = null
)

sealed interface BstStep {
    val descriptionUz: String

    data class Compare(
        val nodeValue: Int,
        val targetValue: Int,
        val goLeft: Boolean?,
        override val descriptionUz: String
    ) : BstStep

    data class Inserted(
        val value: Int,
        val parentValue: Int?,
        val isLeft: Boolean,
        override val descriptionUz: String
    ) : BstStep

    data class AlreadyExists(
        val value: Int,
        override val descriptionUz: String
    ) : BstStep

    data class LimitReached(
        val maxNodes: Int,
        override val descriptionUz: String
    ) : BstStep

    data class Found(
        val value: Int,
        val comparisons: Int,
        override val descriptionUz: String
    ) : BstStep

    data class NotFound(
        val targetValue: Int,
        val comparisons: Int,
        override val descriptionUz: String
    ) : BstStep

    data class Visit(
        val value: Int,
        val order: TraversalOrder,
        val stepOrderIndex: Int,
        override val descriptionUz: String
    ) : BstStep
}

data class BstOperationResult(
    val root: BstNode?,
    val steps: List<BstStep>,
    val visitedOrder: List<Int>,
    val success: Boolean,
    val comparisons: Int
)

data class PositionedNode(
    val value: Int,
    val depth: Int,
    val xNormalized: Float,
    val yNormalized: Float,
    val leftValue: Int?,
    val rightValue: Int?,
    val parentValue: Int?
)

data class PositionedEdge(
    val fromValue: Int,
    val toValue: Int,
    val isLeftChild: Boolean
)

data class GhostSlot(
    val parentValue: Int,
    val isLeft: Boolean,
    val depth: Int,
    val xNormalized: Float,
    val yNormalized: Float
)

data class BstLayout(
    val nodes: List<PositionedNode>,
    val edges: List<PositionedEdge>,
    val ghostSlots: List<GhostSlot>,
    val nodeCount: Int,
    val height: Int
) {
    fun findNode(value: Int): PositionedNode? = nodes.firstOrNull { it.value == value }
}

object BstEngine {
    const val MAX_NODES = 31

    val defaultSampleValues = listOf(50, 28, 72, 16, 42, 64, 90)

    fun buildFromValues(values: List<Int>): BstNode? {
        var current: BstNode? = null
        for (value in values.distinct().take(MAX_NODES)) {
            current = insertInternal(current, value)
        }
        return current
    }

    private fun insertInternal(node: BstNode?, value: Int): BstNode {
        if (node == null) return BstNode(value)
        return when {
            value < node.value -> node.copy(left = insertInternal(node.left, value))
            value > node.value -> node.copy(right = insertInternal(node.right, value))
            else -> node
        }
    }

    fun countNodes(node: BstNode?): Int {
        if (node == null) return 0
        return 1 + countNodes(node.left) + countNodes(node.right)
    }

    fun height(node: BstNode?): Int {
        if (node == null) return 0
        return 1 + maxOf(height(node.left), height(node.right))
    }

    fun toPreorderValues(node: BstNode?): List<Int> {
        if (node == null) return emptyList()
        return listOf(node.value) + toPreorderValues(node.left) + toPreorderValues(node.right)
    }

    fun insert(root: BstNode?, value: Int): BstOperationResult {
        val currentCount = countNodes(root)
        if (root == null) {
            val newRoot = BstNode(value)
            val step = BstStep.Inserted(
                value = value,
                parentValue = null,
                isLeft = false,
                descriptionUz = "$value asosiy bosh orol (ildiz) sifatida qurildi!"
            )
            return BstOperationResult(
                root = newRoot,
                steps = listOf(step),
                visitedOrder = listOf(value),
                success = true,
                comparisons = 0
            )
        }

        val steps = mutableListOf<BstStep>()
        val path = mutableListOf<Int>()
        var cursor: BstNode? = root
        var parent: BstNode? = null
        var isLeft = false
        var comparisons = 0

        while (cursor != null) {
            comparisons++
            path.add(cursor.value)
            when {
                value == cursor.value -> {
                    steps.add(
                        BstStep.Compare(
                            nodeValue = cursor.value,
                            targetValue = value,
                            goLeft = null,
                            descriptionUz = "$value == ${cursor.value} → bu orol xaritada allaqachon bor!"
                        )
                    )
                    steps.add(
                        BstStep.AlreadyExists(
                            value = value,
                            descriptionUz = "BST qoidasiga ko‘ra bir xil raqamli orol qayta qo‘shilmaydi."
                        )
                    )
                    return BstOperationResult(
                        root = root,
                        steps = steps,
                        visitedOrder = path,
                        success = false,
                        comparisons = comparisons
                    )
                }
                value < cursor.value -> {
                    steps.add(
                        BstStep.Compare(
                            nodeValue = cursor.value,
                            targetValue = value,
                            goLeft = true,
                            descriptionUz = "$value < ${cursor.value} → chap ko‘prikdan yuramiz"
                        )
                    )
                    parent = cursor
                    isLeft = true
                    cursor = cursor.left
                }
                else -> {
                    steps.add(
                        BstStep.Compare(
                            nodeValue = cursor.value,
                            targetValue = value,
                            goLeft = false,
                            descriptionUz = "$value > ${cursor.value} → o‘ng ko‘prikdan yuramiz"
                        )
                    )
                    parent = cursor
                    isLeft = false
                    cursor = cursor.right
                }
            }
        }

        if (currentCount >= MAX_NODES) {
            steps.add(
                BstStep.LimitReached(
                    maxNodes = MAX_NODES,
                    descriptionUz = "Xaritada eng ko‘pi bilan $MAX_NODES ta orol bo‘lishi mumkin."
                )
            )
            return BstOperationResult(
                root = root,
                steps = steps,
                visitedOrder = path,
                success = false,
                comparisons = comparisons
            )
        }

        val updatedRoot = insertInternal(root, value)
        val sideUz = if (isLeft) "chap" else "o‘ng"
        steps.add(
            BstStep.Inserted(
                value = value,
                parentValue = parent?.value,
                isLeft = isLeft,
                descriptionUz = "$value oroli ${parent?.value} ning $sideUz ko‘prigiga joylashtirildi!"
            )
        )
        path.add(value)

        return BstOperationResult(
            root = updatedRoot,
            steps = steps,
            visitedOrder = path,
            success = true,
            comparisons = comparisons
        )
    }

    fun search(root: BstNode?, target: Int): BstOperationResult {
        if (root == null) {
            return BstOperationResult(
                root = null,
                steps = listOf(
                    BstStep.NotFound(
                        targetValue = target,
                        comparisons = 0,
                        descriptionUz = "Xarita bo‘sh — avval orollar qo‘shing!"
                    )
                ),
                visitedOrder = emptyList(),
                success = false,
                comparisons = 0
            )
        }

        val steps = mutableListOf<BstStep>()
        val path = mutableListOf<Int>()
        var cursor: BstNode? = root
        var comparisons = 0

        while (cursor != null) {
            comparisons++
            path.add(cursor.value)
            when {
                target == cursor.value -> {
                    steps.add(
                        BstStep.Compare(
                            nodeValue = cursor.value,
                            targetValue = target,
                            goLeft = null,
                            descriptionUz = "$target == ${cursor.value} → Xazina topildi!"
                        )
                    )
                    steps.add(
                        BstStep.Found(
                            value = target,
                            comparisons = comparisons,
                            descriptionUz = "$target-oroldagi xazina $comparisons ta solishtirishda topildi!"
                        )
                    )
                    return BstOperationResult(
                        root = root,
                        steps = steps,
                        visitedOrder = path,
                        success = true,
                        comparisons = comparisons
                    )
                }
                target < cursor.value -> {
                    steps.add(
                        BstStep.Compare(
                            nodeValue = cursor.value,
                            targetValue = target,
                            goLeft = true,
                            descriptionUz = "$target < ${cursor.value} → chap ko‘prikka burilamiz"
                        )
                    )
                    cursor = cursor.left
                }
                else -> {
                    steps.add(
                        BstStep.Compare(
                            nodeValue = cursor.value,
                            targetValue = target,
                            goLeft = false,
                            descriptionUz = "$target > ${cursor.value} → o‘ng ko‘prikka burilamiz"
                        )
                    )
                    cursor = cursor.right
                }
            }
        }

        steps.add(
            BstStep.NotFound(
                targetValue = target,
                comparisons = comparisons,
                descriptionUz = "$target-xazina bu labirintda yo‘q ($comparisons ta qadam tekshirildi)."
            )
        )
        return BstOperationResult(
            root = root,
            steps = steps,
            visitedOrder = path,
            success = false,
            comparisons = comparisons
        )
    }

    fun traverse(root: BstNode?, order: TraversalOrder): BstOperationResult {
        if (root == null) {
            return BstOperationResult(
                root = null,
                steps = emptyList(),
                visitedOrder = emptyList(),
                success = false,
                comparisons = 0
            )
        }
        val visited = mutableListOf<Int>()
        val steps = mutableListOf<BstStep>()

        fun visitNode(node: BstNode) {
            val idx = visited.size + 1
            visited.add(node.value)
            steps.add(
                BstStep.Visit(
                    value = node.value,
                    order = order,
                    stepOrderIndex = idx,
                    descriptionUz = "#$idx: ${node.value}-orol (${order.labelUz})"
                )
            )
        }

        fun dfs(node: BstNode?) {
            if (node == null) return
            when (order) {
                TraversalOrder.INORDER -> {
                    dfs(node.left)
                    visitNode(node)
                    dfs(node.right)
                }
                TraversalOrder.PREORDER -> {
                    visitNode(node)
                    dfs(node.left)
                    dfs(node.right)
                }
                TraversalOrder.POSTORDER -> {
                    dfs(node.left)
                    dfs(node.right)
                    visitNode(node)
                }
            }
        }

        dfs(root)
        return BstOperationResult(
            root = root,
            steps = steps,
            visitedOrder = visited,
            success = true,
            comparisons = visited.size
        )
    }

    /**
     * Finds the exact parent and side where `newValue` should be inserted in `root`.
     */
    fun expectedInsertTarget(root: BstNode?, newValue: Int): Pair<Int, Boolean>? {
        if (root == null) return null
        var cursor: BstNode? = root
        while (cursor != null) {
            if (newValue == cursor.value) return null
            if (newValue < cursor.value) {
                if (cursor.left == null) return cursor.value to true
                cursor = cursor.left
            } else {
                if (cursor.right == null) return cursor.value to false
                cursor = cursor.right
            }
        }
        return null
    }

    fun computeLayout(root: BstNode?): BstLayout {
        if (root == null) {
            return BstLayout(
                nodes = emptyList(),
                edges = emptyList(),
                ghostSlots = emptyList(),
                nodeCount = 0,
                height = 0
            )
        }

        val totalNodes = countNodes(root)
        val treeHeight = height(root).coerceAtLeast(1)

        // Assign inorder x-indices so nodes never overlap horizontally
        val xIndices = mutableMapOf<Int, Int>()
        var inorderCounter = 0
        fun assignInorder(node: BstNode?) {
            if (node == null) return
            assignInorder(node.left)
            xIndices[node.value] = inorderCounter++
            assignInorder(node.right)
        }
        assignInorder(root)

        val nodes = mutableListOf<PositionedNode>()
        val edges = mutableListOf<PositionedEdge>()
        val ghostSlots = mutableListOf<GhostSlot>()

        val denomX = (totalNodes - 1).coerceAtLeast(1).toFloat()
        val maxDepthForSlots = treeHeight.toFloat()

        fun collect(node: BstNode, depth: Int, parent: BstNode?) {
            val idx = xIndices[node.value] ?: 0
            val xNorm = if (totalNodes == 1) 0.5f else 0.1f + 0.8f * (idx / denomX)
            val yNorm = if (treeHeight == 1) 0.25f else 0.12f + 0.70f * (depth.toFloat() / maxDepthForSlots)

            nodes.add(
                PositionedNode(
                    value = node.value,
                    depth = depth,
                    xNormalized = xNorm,
                    yNormalized = yNorm,
                    leftValue = node.left?.value,
                    rightValue = node.right?.value,
                    parentValue = parent?.value
                )
            )

            if (parent != null) {
                edges.add(
                    PositionedEdge(
                        fromValue = parent.value,
                        toValue = node.value,
                        isLeftChild = node.value < parent.value
                    )
                )
            }

            val childY = 0.12f + 0.70f * ((depth + 1).toFloat() / maxDepthForSlots)
            val horizontalOffset = (0.36f / (1 shl depth).coerceAtLeast(1)).coerceAtLeast(0.055f)

            if (node.left != null) {
                collect(node.left, depth + 1, node)
            } else {
                ghostSlots.add(
                    GhostSlot(
                        parentValue = node.value,
                        isLeft = true,
                        depth = depth + 1,
                        xNormalized = (xNorm - horizontalOffset).coerceIn(0.06f, 0.94f),
                        yNormalized = childY.coerceIn(0.12f, 0.92f)
                    )
                )
            }

            if (node.right != null) {
                collect(node.right, depth + 1, node)
            } else {
                ghostSlots.add(
                    GhostSlot(
                        parentValue = node.value,
                        isLeft = false,
                        depth = depth + 1,
                        xNormalized = (xNorm + horizontalOffset).coerceIn(0.06f, 0.94f),
                        yNormalized = childY.coerceIn(0.12f, 0.92f)
                    )
                )
            }
        }

        collect(root, 0, null)
        return BstLayout(
            nodes = nodes,
            edges = edges,
            ghostSlots = ghostSlots,
            nodeCount = totalNodes,
            height = treeHeight
        )
    }
}
