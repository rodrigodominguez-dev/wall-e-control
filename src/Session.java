package dev.reviva.robot;

/** State machine shared by Android lifecycle handling and deterministic tests. */
final class Session {
    enum Action { NONE, RESTORE, POLL, WAIT, LOGIN }
    boolean visible,online,selected,remembered,expired,paused;
    long last=-1,retryAt;
    void stop(){visible=false;}
    void detach(){paused=true;selected=false;last=-1;retryAt=0;}
    void bind(boolean saved){selected=true;remembered=saved;expired=false;paused=false;retryAt=0;last=-1;}
    void reject(){expired=true;remembered=false;selected=false;}
    Action resume(long now,boolean changed){
        if(!visible||paused)return Action.NONE;
        if(expired)return Action.LOGIN;
        if(!selected&&!remembered)return Action.NONE;
        if(!online||now<retryAt)return Action.WAIT;
        if(!selected)return Action.RESTORE;
        return changed||last<0||now-last>=15000?Action.POLL:Action.WAIT;
    }
    static int nextSeconds(boolean offline,boolean stale,boolean requested){
        if(requested)return 15;
        return offline?120:stale?60:30;
    }
    static boolean background(boolean enabled,boolean inApp,boolean saved,long elapsed){
        return enabled&&!inApp&&saved&&elapsed>=900000L;
    }
}
