package cards;

/**
 * Represents the four suits of a standard deck of playing cards
 */
public enum Suit {
    HEARTS("H"),
    DIAMONDS("D"), 
    CLUBS("C"),
    SPADES("S");
    
    private String symbol;
    
    /**
     * Constructor for Suit enum
     * @param symbol the Unicode symbol for the suit
     */
    Suit(String symbol) {
        this.symbol = symbol;
    }
    
    /**
     * Returns the color of the suit
     * @return Color.RED for Hearts and Diamonds, Color.BLACK for Clubs and Spades
     */
    public Color getColor() {
        switch (this) {
            case HEARTS:
            case DIAMONDS:
                return Color.Red;
            case CLUBS:
            case SPADES:
                return Color.Black;
            default:
                throw new IllegalStateException("Unknown suit: " + this);
        }
    }
    
    /**
     * Checks if this suit is red (Hearts or Diamonds)
     * @return true if the suit is red, false otherwise
     */
    public boolean isRed() {
        return this == HEARTS || this == DIAMONDS;
    }
    
    /**
     * Checks if this suit is black (Clubs or Spades)
     * @return true if the suit is black, false otherwise
     */
    public boolean isBlack() {
        return this == CLUBS || this == SPADES;
    }
    
    /**
     * Returns the Unicode symbol for the suit
     * @return the suit symbol as a String
     */
    public String getSymbol() {
        return symbol;
    }
    
    @Override
    public String toString() {
        return symbol;
    }
}