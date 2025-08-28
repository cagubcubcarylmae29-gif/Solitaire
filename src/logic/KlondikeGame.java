package logic;

import cards.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Console-based Klondike Solitaire auto-player with backtracking and refined move prioritization.
 * Move priority: 1) to foundation (tableau → foundation, waste → foundation)
 * 2) flip face-down cards 3) waste → tableau 4) tableau ↔ tableau (with heuristic)
 * 5) draw from stock or recycle
 */
public class KlondikeGame {
    private Deck deck;
    private List<Stack<Card>> tableau = new ArrayList<>(); // 7 tableau piles
    private List<Stack<Card>> foundations = new ArrayList<>(); // 4 foundation piles
    private Stack<Card> stock = new Stack<>();
    private Stack<Card> waste = new Stack<>();
    private final boolean shuffle;
    private final boolean drawThree;
    private Set<String> previousGameStates = new HashSet<>();
    private List<String> moveLog = new ArrayList<>(); // Track move descriptions
    private int consecutiveTableauMoves = 0;
    private List<Card> initialDeckOrder = new ArrayList<>();
    private int foundationMoves = 0, tableauMoves = 0, flipMoves = 0, wasteMoves = 0, drawMoves = 0, recycleMoves = 0;
    private static class GameState {
        List<Stack<Card>> tableau;
        List<Stack<Card>> foundations;
        Stack<Card> stock;
        Stack<Card> waste;
        GameState(List<Stack<Card>> tableau, List<Stack<Card>> foundations, Stack<Card> stock, Stack<Card> waste) {
            this.tableau = deepCopyStacks(tableau);
            this.foundations = deepCopyStacks(foundations);
            this.stock = new Stack<>();
            this.stock.addAll(stock);
            this.waste = new Stack<>();
            this.waste.addAll(waste);
        }
    }
    private Deque<GameState> stateHistory = new ArrayDeque<>();
    private static final int MAX_STATE_HISTORY = 10; // Increased for draw-three mode

    public KlondikeGame(String deckFile, boolean shuffleCards, boolean drawThree) {
        this.shuffle = shuffleCards;
        this.drawThree = drawThree;
        deck = new Deck();
        try {
            deck.loadFromFile(deckFile, shuffle);
            validateDeck();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize deck: " + e.getMessage(), e);
        }
        initGame();
    }

    public KlondikeGame(boolean shuffleCards, boolean drawThree) {
        this("input.txt", shuffleCards, drawThree);
    }

    public KlondikeGame() {
        this(false, false);
    }

    private void validateDeck() {
        List<Card> cards = deck.getCards();
        if (cards.size() != 52) {
            throw new IllegalStateException("Deck must contain exactly 52 cards, found: " + cards.size());
        }
        Set<Card> uniqueCards = new HashSet<>(cards);
        if (uniqueCards.size() != 52) {
            throw new IllegalStateException("Deck contains duplicate cards");
        }
        if (!shuffle) {
            checkBasicSolvability(cards);
        }
    }

    private void checkBasicSolvability(List<Card> cards) {
        // Basic solvability check: Ensure Aces are not buried too deeply in tableau
        int tableauCardCount = 28; // First 28 cards go to tableau (1+2+...+7)
        for (int i = 0; i < tableauCardCount; i++) {
            Card card = cards.get(i);
            if (card.getRank() == Rank.ACE) {
                int pileIndex = getTableauPileIndex(i);
                int positionInPile = i - getTableauStartIndex(pileIndex);
                if (positionInPile > 3 && !card.isFaceUp()) {
                    System.out.println("Warning: Ace of " + card.getSuit() + " is buried in Pile " + 
                                       (pileIndex + 1) + ", position " + positionInPile + ". Game may be unsolvable.");
                }
            }
        }
    }

    private int getTableauStartIndex(int pileIndex) {
        // Calculate starting index for each tableau pile (0-based)
        return pileIndex * (pileIndex + 1) / 2;
    }

    private int getTableauPileIndex(int cardIndex) {
        // Determine which pile a card index belongs to
        int pile = 0;
        int total = 0;
        while (total <= cardIndex && pile < 7) {
            total += pile + 1;
            pile++;
        }
        return pile - 1;
    }

    private void initGame() {
        System.out.println("\n========================================");
        System.out.println("KLONDIKE SOLITAIRE - GAME INITIALIZATION");
        System.out.println("========================================");
        System.out.println("Shuffle mode: " + (shuffle ? "ENABLED" : "DISABLED"));
        System.out.println("Draw mode: " + (drawThree ? "Draw 3" : "Draw 1"));

        List<Card> allCards = deck.getCards();
        initialDeckOrder.addAll(allCards);

        System.out.println("\n=== INITIAL DECK ORDER (52 cards) ===");
        Map<Suit, List<Card>> suitMap = new TreeMap<>();
        for (Suit suit : Suit.values()) {
            suitMap.put(suit, new ArrayList<>());
        }
        for (Card card : allCards) {
            suitMap.get(card.getSuit()).add(card);
        }
        for (Map.Entry<Suit, List<Card>> entry : suitMap.entrySet()) {
            System.out.print(entry.getKey() + ": ");
            List<Card> cards = entry.getValue();
            for (int i = 0; i < cards.size(); i++) {
                Card card = cards.get(i);
                String cardStr = card.getSuit().getSymbol() + "-" + card.getRank().getSymbol();
                System.out.print(cardStr);
                if (i < cards.size() - 1) System.out.print(", ");
            }
            System.out.println();
        }
        System.out.println();

        for (int i = 0; i < 4; i++) {
            foundations.add(new Stack<>());
        }

        int index = 0;
        System.out.println("=== TABLEAU INITIAL SETUP ===");
        for (int i = 0; i < 7; i++) {
            Stack<Card> pile = new Stack<>();
            System.out.print("Pile " + (i + 1) + ": ");
            for (int j = 0; j <= i; j++) {
                Card card = allCards.get(index++);
                String cardStr = card.getSuit().getSymbol() + "-" + card.getRank().getSymbol();
                if (j < i) {
                    card.setFaceUp(false);
                    System.out.print(cardStr + " ");
                } else {
                    card.setFaceUp(true);
                    System.out.print(cardStr + " ");
                }
                pile.push(card);
            }
            System.out.println(" (Top card face-up)");
            tableau.add(pile);
        }

        System.out.print("\n=== STOCK INITIAL SETUP ===\nStock (" + (allCards.size() - index) + " cards): ");
        int stockStartIndex = index;
        while (index < allCards.size()) {
            Card card = allCards.get(index);
            String cardStr = card.getSuit().getSymbol() + "-" + card.getRank().getSymbol();
            card.setFaceUp(false);
            stock.push(card);
            System.out.print(cardStr + " ");
            if ((index - stockStartIndex + 1) % 13 == 0 && index < allCards.size() - 1) {
                System.out.print("\n       ");
            }
            index++;
        }
        System.out.println("\n\n========================================\n");
    }

    private void displayGame() {
        System.out.println("\n=== Current Game State ===");
        System.out.println("Foundations:");
        for (int i = 0; i < foundations.size(); i++) {
            String suit = foundations.get(i).isEmpty() ? "" : " (" + foundations.get(i).peek().getSuit() + ")";
            System.out.print("  F" + (i + 1) + suit + ": ");
            System.out.println(foundations.get(i).isEmpty() ? "[empty]" : foundations.get(i).peek() + " (" + foundations.get(i).size() + " cards)");
        }

        System.out.println("\nTableau:");
        for (int i = 0; i < tableau.size(); i++) {
            System.out.print("  Pile " + (i + 1) + " (" + tableau.get(i).size() + " cards): ");
            if (tableau.get(i).isEmpty()) {
                System.out.print("[empty]");
            } else {
                for (Card c : tableau.get(i)) {
                    System.out.print(c.isFaceUp() ? c + " " : "[??] ");
                }
            }
            System.out.println();
        }

        System.out.println("\nStock: " + stock.size() + " cards");
        System.out.print("Waste: ");
        if (waste.isEmpty()) {
            System.out.println("[empty]");
        } else {
            Stack<Card> tempStack = new Stack<>();
            int count = drawThree ? Math.min(3, waste.size()) : 1;
            for (int i = 0; i < count; i++) {
                if (!waste.isEmpty()) {
                    tempStack.push(waste.pop());
                }
            }
            for (int i = tempStack.size() - 1; i >= 0; i--) {
                System.out.print(tempStack.get(i) + " ");
            }
            while (!tempStack.isEmpty()) {
                waste.push(tempStack.pop());
            }
            System.out.println("(top)");
        }
        System.out.println("----------------------------");
    }

    private void logBlockingCards() {
        for (int i = 0; i < tableau.size(); i++) {
            Stack<Card> pile = tableau.get(i);
            if (!pile.isEmpty() && pile.peek().isFaceUp() && !canMoveToFoundation(pile.peek())) {
                moveLog.add("DEBUG: Blocking card in Pile " + (i + 1) + ": " + pile.peek());
                System.out.println("  → DEBUG: Blocking card in Pile " + (i + 1) + ": " + pile.peek());
            }
        }
    }

    private int getDynamicTableauMoveLimit() {
        int faceDownCards = tableau.stream()
            .mapToInt(pile -> (int) pile.stream().filter(c -> !c.isFaceUp()).count())
            .sum();
        return 10 + faceDownCards * 2; // Scale limit based on face-down cards
    }

    public void play() {
        boolean moved;
        int moveCounter = 0;
        int maxMoves = 3000;
        int stallCounter = 0;
        int maxStallMoves = 100;
        int backtrackAttempts = 0;
        int maxBacktrackAttempts = 5;

        System.out.println("\n=== STARTING GAME ===");
        displayGame();

        do {
            moved = false;
            moveCounter++;

            if (moveCounter > maxMoves) {
                moveLog.add("Game stopped: Maximum moves (" + maxMoves + ") reached");
                System.out.println("\n*** GAME STOPPED: Maximum moves (" + maxMoves + ") reached ***");
                break;
            }

            String currentState = getGameStateHash();
            if (previousGameStates.contains(currentState)) {
                if (backtrackAttempts < maxBacktrackAttempts && !stateHistory.isEmpty()) {
                    moveLog.add("Loop detected: Backtracking to previous state");
                    System.out.println("*** LOOP DETECTED: Backtracking to previous state ***");
                    restorePreviousState();
                    backtrackAttempts++;
                    consecutiveTableauMoves = 0; // Reset on backtrack
                    continue;
                } else {
                    moveLog.add("Game stopped: Repeated game state (loop detected)");
                    System.out.println("\n*** GAME STOPPED: Repeated game state (loop detected) ***");
                    break;
                }
            }
            previousGameStates.add(currentState);
            saveState();

            System.out.println("\n--- Move " + moveCounter + " ---");
            int foundationsBefore = getFoundationCount();

            // Periodically log blocking cards (e.g., every 50 moves)
            if (moveCounter % 50 == 0) {
                logBlockingCards();
            }

            // 1) Move to foundation from tableau
            for (int i = 0; i < tableau.size(); i++) {
                Stack<Card> pile = tableau.get(i);
                if (!pile.isEmpty() && pile.peek().isFaceUp() && canMoveToFoundation(pile.peek())) {
                    Card c = pile.pop();
                    int foundationIndex = moveToFoundationWithIndex(c);
                    String move = "FOUNDATION MOVE: " + c + " from Tableau Pile " + (i + 1) + 
                                  " to Foundation " + (foundationIndex + 1);
                    System.out.println("✓ " + move);
                    moveLog.add(move);
                    if (!pile.isEmpty() && !pile.peek().isFaceUp()) {
                        pile.peek().setFaceUp(true);
                        String flip = "Auto-flipped: " + pile.peek() + " in Pile " + (i + 1);
                        System.out.println("  → " + flip);
                        moveLog.add(flip);
                        flipMoves++;
                    }
                    foundationMoves++;
                    moved = true;
                    consecutiveTableauMoves = 0; // Reset on foundation move
                    displayGame();
                    break;
                }
            }

            // 2) Move from waste to foundation
            if (!moved && !waste.isEmpty() && canMoveToFoundation(waste.peek())) {
                Card c = waste.pop();
                int foundationIndex = moveToFoundationWithIndex(c);
                String move = "FOUNDATION MOVE: " + c + " from Waste to Foundation " + (foundationIndex + 1);
                System.out.println("✓ " + move);
                moveLog.add(move);
                foundationMoves++;
                moved = true;
                consecutiveTableauMoves = 0; // Reset on foundation move
                displayGame();
            }

            // 3) Flip face-down cards
            if (!moved) {
                for (int i = 0; i < tableau.size(); i++) {
                    Stack<Card> pile = tableau.get(i);
                    if (!pile.isEmpty() && !pile.peek().isFaceUp()) {
                        pile.peek().setFaceUp(true);
                        String move = "FLIP: Revealed " + pile.peek() + " in Tableau Pile " + (i + 1);
                        System.out.println("✓ " + move);
                        moveLog.add(move);
                        flipMoves++;
                        moved = true;
                        consecutiveTableauMoves = 0; // Reset on flip
                        displayGame();
                        break;
                    }
                }
            }

            // 4) Move from waste to tableau
            if (!moved && !waste.isEmpty()) {
                Stack<Card> visibleWaste = new Stack<>();
                int count = drawThree ? Math.min(3, waste.size()) : 1;
                for (int i = 0; i < count; i++) {
                    if (!waste.isEmpty()) {
                        visibleWaste.push(waste.pop());
                    }
                }
                if (!visibleWaste.isEmpty()) {
                    Card top = visibleWaste.peek();
                    for (int i = 0; i < tableau.size(); i++) {
                        Stack<Card> pile = tableau.get(i);
                        if (canPlaceOnTableau(top, pile)) {
                            visibleWaste.pop();
                            pile.push(top);
                            String move = "TABLEAU MOVE: " + top + " from Waste to Tableau Pile " + (i + 1);
                            System.out.println("✓ " + move);
                            moveLog.add(move);
                            wasteMoves++;
                            moved = true;
                            consecutiveTableauMoves = 0; // Reset on waste move
                            displayGame();
                            break;
                        }
                    }
                }
                while (!visibleWaste.isEmpty()) {
                    waste.push(visibleWaste.pop());
                }
            }

            // 5) Tableau-to-tableau moves with heuristic
            if (!moved && consecutiveTableauMoves < getDynamicTableauMoveLimit()) {
                for (int fromPile = 0; fromPile < tableau.size(); fromPile++) {
                    if (tableau.get(fromPile).isEmpty()) continue;
                    if (moveTableauToTableauSmart(fromPile)) {
                        tableauMoves++;
                        moved = true;
                        consecutiveTableauMoves++;
                        displayGame();
                        break;
                    }
                }
            }

            // 6) Draw from stock or recycle waste
            if (!moved) {
                if (stock.isEmpty() && !waste.isEmpty()) {
                    recycleWasteToStock();
                    String move = "RECYCLE: Moved " + stock.size() + " cards from Waste to Stock";
                    System.out.println("✓ " + move);
                    moveLog.add(move);
                    recycleMoves++;
                    moved = true;
                    consecutiveTableauMoves = 0; // Reset on recycle
                    displayGame();
                } else if (!stock.isEmpty()) {
                    int drawAmount = drawThree ? Math.min(3, stock.size()) : 1;
                    System.out.print("✓ DRAW: ");
                    List<Card> drawnCards = new ArrayList<>();
                    for (int i = 0; i < drawAmount; i++) {
                        Card card = stock.pop();
                        card.setFaceUp(true);
                        waste.push(card);
                        drawnCards.add(card);
                        System.out.print(card + " ");
                    }
                    String move = "DRAW: " + drawnCards.stream().map(Card::toString).collect(Collectors.joining(", ")) + " from Stock to Waste";
                    System.out.println("from Stock to Waste");
                    moveLog.add(move);
                    drawMoves++;
                    moved = true;
                    consecutiveTableauMoves = 0; // Reset on draw
                    displayGame();
                } else {
                    moveLog.add("NO DRAW: Stock is empty");
                    System.out.println("✗ NO DRAW: Stock is empty");
                }
            }

            // Check for progress
            int foundationsAfter = getFoundationCount();
            if (foundationsAfter > foundationsBefore) {
                stallCounter = 0;
                backtrackAttempts = 0;
            } else {
                stallCounter++;
                if (stallCounter > maxStallMoves) {
                    if (backtrackAttempts < maxBacktrackAttempts && !stateHistory.isEmpty()) {
                        String move = "STALLED: Backtracking to previous state";
                        moveLog.add(move);
                        System.out.println("*** STALLED: Backtracking to previous state ***");
                        restorePreviousState();
                        backtrackAttempts++;
                        consecutiveTableauMoves = 0; // Reset on backtrack
                        continue;
                    } else {
                        moveLog.add("Game stopped: No progress in " + maxStallMoves + " moves");
                        System.out.println("\n*** GAME STOPPED: No progress in " + maxStallMoves + " moves ***");
                        System.out.println("Debug: Last state: " + currentState);
                        System.out.println("Debug: Cards preventing progress:");
                        for (int i = 0; i < tableau.size(); i++) {
                            Stack<Card> pile = tableau.get(i);
                            if (!pile.isEmpty() && pile.peek().isFaceUp() && !canMoveToFoundation(pile.peek())) {
                                System.out.println("  Pile " + (i + 1) + ": " + pile.peek() + " cannot move to foundation");
                            }
                        }
                        break;
                    }
                }
            }

            if (getFoundationCount() == 52) {
                break;
            }

            if (!moved) {
                String move = "NO MOVES AVAILABLE";
                System.out.println("✗ " + move);
                moveLog.add(move);
            }

        } while (moved || backtrackAttempts < maxBacktrackAttempts);

        System.out.println("\n========================================");
        System.out.println("              GAME OVER");
        System.out.println("========================================");
        printFinalGameState();
    }

    private static List<Stack<Card>> deepCopyStacks(List<Stack<Card>> original) {
        List<Stack<Card>> copy = new ArrayList<>();
        for (Stack<Card> stack : original) {
            Stack<Card> newStack = new Stack<>();
            newStack.addAll(stack);
            copy.add(newStack);
        }
        return copy;
    }

    private void saveState() {
        stateHistory.addFirst(new GameState(tableau, foundations, stock, waste));
        if (stateHistory.size() > MAX_STATE_HISTORY) {
            stateHistory.removeLast();
        }
    }

    private void restorePreviousState() {
        if (stateHistory.isEmpty()) return;
        GameState state = stateHistory.removeFirst();
        tableau = deepCopyStacks(state.tableau);
        foundations = deepCopyStacks(state.foundations);
        stock = new Stack<>();
        stock.addAll(state.stock);
        waste = new Stack<>();
        waste.addAll(state.waste);
        consecutiveTableauMoves = 0;
        previousGameStates.clear();
    }

    private int getFoundationCount() {
        return foundations.stream().mapToInt(Stack::size).sum();
    }

    private boolean canMoveToFoundation(Card c) {
        for (Stack<Card> foundation : foundations) {
            if (foundation.isEmpty()) {
                if (c.getRank() == Rank.ACE) {
                    return true;
                }
            } else {
                Card top = foundation.peek();
                if (top.getSuit() == c.getSuit() && c.getValue() == top.getValue() + 1) {
                    return true;
                }
            }
        }
        return false;
    }

    private int moveToFoundationWithIndex(Card c) {
        for (int i = 0; i < foundations.size(); i++) {
            Stack<Card> foundation = foundations.get(i);
            if (foundation.isEmpty() && c.getRank() == Rank.ACE) {
                foundation.push(c);
                return i;
            } else if (!foundation.isEmpty()) {
                Card top = foundation.peek();
                if (top.getSuit() == c.getSuit() && c.getValue() == top.getValue() + 1) {
                    foundation.push(c);
                    return i;
                }
            }
        }
        return -1;
    }

    private boolean canPlaceOnTableau(Card c, Stack<Card> pile) {
        if (pile.isEmpty()) {
            return c.getRank() == Rank.KING;
        } else {
            Card top = pile.peek();
            return top.isFaceUp() && top.getColor() != c.getColor() && c.getValue() == top.getValue() - 1;
        }
    }

    private boolean moveTableauToTableauSmart(int fromPileIndex) {
        Stack<Card> fromPile = tableau.get(fromPileIndex);
        if (fromPile.isEmpty()) return false;

        List<Card> faceUpCards = new ArrayList<>();
        for (Card card : fromPile) {
            if (card.isFaceUp()) {
                faceUpCards.add(card);
            }
        }

        if (faceUpCards.isEmpty()) return false;

        // Prioritize moves that expose face-down cards or enable foundation moves
        for (int seqLength = faceUpCards.size(); seqLength >= 1; seqLength--) {
            if (fromPile.size() > seqLength && !fromPile.get(fromPile.size() - seqLength - 1).isFaceUp()) {
                List<Card> sequence = faceUpCards.subList(faceUpCards.size() - seqLength, faceUpCards.size());
                if (!isValidDescendingSequence(sequence)) continue;
                Card bottomCard = sequence.get(0);
                for (int toPileIndex = 0; toPileIndex < tableau.size(); toPileIndex++) {
                    if (toPileIndex == fromPileIndex) continue;
                    Stack<Card> toPile = tableau.get(toPileIndex);
                    if (canPlaceOnTableau(bottomCard, toPile) && isMoveBeneficial(fromPileIndex, toPileIndex, seqLength)) {
                        moveCardSequence(fromPileIndex, toPileIndex, seqLength);
                        return true;
                    }
                }
            }
        }

        // Fallback to other valid moves if beneficial
        for (int seqLength = faceUpCards.size(); seqLength >= 1; seqLength--) {
            List<Card> sequence = faceUpCards.subList(faceUpCards.size() - seqLength, faceUpCards.size());
            if (!isValidDescendingSequence(sequence)) continue;
            Card bottomCard = sequence.get(0);
            for (int toPileIndex = 0; toPileIndex < tableau.size(); toPileIndex++) {
                if (toPileIndex == fromPileIndex) continue;
                Stack<Card> toPile = tableau.get(toPileIndex);
                if (canPlaceOnTableau(bottomCard, toPile) && isMoveBeneficial(fromPileIndex, toPileIndex, seqLength)) {
                    moveCardSequence(fromPileIndex, toPileIndex, seqLength);
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isMoveBeneficial(int fromPileIndex, int toPileIndex, int numCards) {
        Stack<Card> fromPile = tableau.get(fromPileIndex);
        Stack<Card> toPile = tableau.get(toPileIndex);

        // Check if move exposes a card that can go to foundation
        if (fromPile.size() > numCards && !fromPile.get(fromPile.size() - numCards - 1).isFaceUp()) {
            Card exposedCard = fromPile.get(fromPile.size() - numCards - 1);
            exposedCard.setFaceUp(true); // Temporarily flip to check
            boolean beneficial = canMoveToFoundation(exposedCard);
            exposedCard.setFaceUp(false); // Revert
            return beneficial;
        }

        // Allow move to empty pile with King
        if (toPile.isEmpty() && numCards > 0 && fromPile.get(fromPile.size() - numCards).getRank() == Rank.KING) {
            return true;
        }

        // Allow if it unblocks a higher card that can move to foundation
        for (int i = fromPile.size() - numCards - 1; i >= 0; i--) {
            if (fromPile.get(i).isFaceUp() && canMoveToFoundation(fromPile.get(i))) {
                return true;
            }
        }

        return false; // Avoid unnecessary moves
    }

    private boolean isValidDescendingSequence(List<Card> sequence) {
        if (sequence.size() <= 1) return true;
        for (int i = 0; i < sequence.size() - 1; i++) {
            Card current = sequence.get(i);
            Card next = sequence.get(i + 1);
            if (current.getColor() == next.getColor() || next.getValue() != current.getValue() - 1) {
                return false;
            }
        }
        return true;
    }

    private void moveCardSequence(int fromPileIndex, int toPileIndex, int numCards) {
        Stack<Card> fromPile = tableau.get(fromPileIndex);
        Stack<Card> toPile = tableau.get(toPileIndex);

        List<Card> cardsToMove = new ArrayList<>();
        for (int i = 0; i < numCards; i++) {
            cardsToMove.add(0, fromPile.pop());
        }
        for (Card card : cardsToMove) {
            toPile.push(card);
        }

        String move;
        if (numCards == 1) {
            move = "TABLEAU MOVE: " + cardsToMove.get(0) + " from Pile " + 
                   (fromPileIndex + 1) + " to Pile " + (toPileIndex + 1);
            System.out.println("✓ " + move);
            moveLog.add(move);
        } else {
            move = "TABLEAU MOVE: Sequence [" + 
                   cardsToMove.stream().map(Card::toString).collect(Collectors.joining(", ")) + 
                   "] from Pile " + (fromPileIndex + 1) + " to Pile " + (toPileIndex + 1);
            System.out.println("✓ " + move);
            moveLog.add(move);
        }

        if (!fromPile.isEmpty() && !fromPile.peek().isFaceUp()) {
            fromPile.peek().setFaceUp(true);
            String flip = "Auto-flipped: " + fromPile.peek() + " in Pile " + (fromPileIndex + 1);
            System.out.println("  → " + flip);
            moveLog.add(flip);
            flipMoves++;
        }
    }

    private void recycleWasteToStock() {
        Stack<Card> tempStack = new Stack<>();
        while (!waste.isEmpty()) {
            Card card = waste.pop();
            card.setFaceUp(false);
            tempStack.push(card);
        }
        while (!tempStack.isEmpty()) {
            stock.push(tempStack.pop());
        }
    }

    private String getGameStateHash() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < tableau.size(); i++) {
            sb.append("T").append(i).append(":");
            for (Card card : tableau.get(i)) {
                sb.append(card.toString()).append(card.isFaceUp() ? "U" : "D").append(",");
            }
            sb.append("|");
        }
        for (int i = 0; i < foundations.size(); i++) {
            sb.append("F").append(i).append(":");
            if (!foundations.get(i).isEmpty()) {
                sb.append(foundations.get(i).peek().toString());
            }
            sb.append("|");
        }
        sb.append("W:");
        if (!waste.isEmpty()) {
            sb.append(waste.peek().toString());
        }
        sb.append("|S:").append(stock.size());
        return sb.toString();
    }

    private void printFinalGameState() {
        int foundationCards = getFoundationCount();
        System.out.println("\nFinal Statistics:");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Move Summary:");
        System.out.println("  Foundation moves: " + foundationMoves);
        System.out.println("  Tableau moves: " + tableauMoves);
        System.out.println("  Flip moves: " + flipMoves);
        System.out.println("  Waste to tableau moves: " + wasteMoves);
        System.out.println("  Draw moves: " + drawMoves);
        System.out.println("  Recycle moves: " + recycleMoves);
        System.out.println("\nMove Log (last 20 moves):");
        int start = Math.max(0, moveLog.size() - 20);
        for (int i = start; i < moveLog.size(); i++) {
            System.out.println("  " + (i + 1) + ": " + moveLog.get(i));
        }
        System.out.println("\nFoundations:");
        for (int i = 0; i < foundations.size(); i++) {
            Stack<Card> foundation = foundations.get(i);
            System.out.print("  Foundation " + (i + 1) + ": ");
            if (foundation.isEmpty()) {
                System.out.println("Empty");
            } else {
                System.out.println(foundation.peek().getSuit() + " - " + foundation.size() + " cards (up to " + foundation.peek() + ")");
            }
        }
        System.out.println("\nTableau:");
        int totalTableauCards = 0;
        for (int i = 0; i < tableau.size(); i++) {
            Stack<Card> pile = tableau.get(i);
            int faceUp = 0, faceDown = 0;
            for (Card card : pile) {
                if (card.isFaceUp()) faceUp++;
                else faceDown++;
            }
            totalTableauCards += pile.size();
            if (!pile.isEmpty()) {
                System.out.print("  Pile " + (i + 1) + ": " + pile.size() + 
                                 " cards (" + faceUp + " up, " + faceDown + " down)");
                if (foundationCards < 52) {
                    System.out.print(" [");
                    for (Card card : pile) {
                        System.out.print(card.isFaceUp() ? card + " " : "[??] ");
                    }
                    System.out.print("]");
                }
                System.out.println();
            }
        }
        System.out.println("\nRemaining:");
        System.out.println("  Stock: " + stock.size() + " cards");
        if (foundationCards < 52 && !stock.isEmpty()) {
            System.out.print("    Stock cards: ");
            List<Card> stockCards = new ArrayList<>(stock);
            for (int i = 0; i < stockCards.size(); i++) {
                System.out.print(stockCards.get(i));
                if (i < stockCards.size() - 1) System.out.print(", ");
            }
            System.out.println();
        }
        System.out.println("  Waste: " + waste.size() + " cards");
        if (foundationCards < 52 && !waste.isEmpty()) {
            System.out.print("    Waste cards (top): ");
            Stack<Card> tempStack = new Stack<>();
            int count = drawThree ? Math.min(3, waste.size()) : 1;
            for (int i = 0; i < count; i++) {
                if (!waste.isEmpty()) {
                    tempStack.push(waste.pop());
                }
            }
            for (int i = tempStack.size() - 1; i >= 0; i--) {
                System.out.print(tempStack.get(i));
                if (i > 0) System.out.print(", ");
            }
            System.out.println();
            while (!tempStack.isEmpty()) {
                waste.push(tempStack.pop());
            }
        }
        System.out.println("\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("Total cards in foundations: " + foundationCards + "/52");
        if (foundationCards == 52) {
            System.out.println("\n★★★ CONGRATULATIONS! YOU WON! ★★★");
            if (!shuffle) {
                System.out.println("✓ Game won without shuffling - deck order is solvable!");
            }
        } else {
            System.out.println("\nGame incomplete. Cards remaining: " + (52 - foundationCards));
            if (!shuffle) {
                System.out.println("✗ Failed to win with this deck order.");
                System.out.println("  Debug: Check if input.txt provides a solvable deck or refine move prioritization.");
            }
        }
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
    }
}