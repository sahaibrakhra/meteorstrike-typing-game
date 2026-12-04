package meteorstrike.logic;

/**
 * The phases the game can be in.
 *
 * @author Ettore Woods
 */
public enum GameState {
    /** Not in a level: on a menu screen. */
    MENU,
    /** A level is running. */
    PLAYING,
    /** The level is paused. */
    PAUSED,
    /** The planet's shield ran out and the level is lost. */
    GAME_OVER,
    /** The level was won. */
    LEVEL_CLEARED
}
