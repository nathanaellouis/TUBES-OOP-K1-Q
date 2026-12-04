package core.state;

/** Aksi abstrak hasil terjemahan input keyboard. */
public enum InputAction {
    MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT,
    PLACE_BOMB,
    SELECT_NORMAL, SELECT_PUMPED, SELECT_REMOTE,
    DETONATE, PAUSE,
    MENU_UP, MENU_DOWN, CONFIRM, BACK
}