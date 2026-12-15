package dev.reviva.robot;
import android.view.*;
import android.widget.*;
final class Pull extends ScrollView {
    final Main a;
    float start,x;
    boolean tracking,dragged;
    Pull(Main owner){super(owner);a=owner;}
    public boolean dispatchTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                start=e.getY();x=e.getX();tracking=a.ui!=null&&a.ui.active==0&&getScrollY()==0&&a.ui.update.isEnabled();dragged=false;break;
            case MotionEvent.ACTION_MOVE:
                if(tracking){
                    float dy=e.getY()-start;
                    if(!dragged&&(dy<0||Math.abs(e.getX()-x)>a.dp(28)))tracking=false;
                    else if(dy>a.dp(12)||dragged){
                        dragged=true;getChildAt(0).setTranslationY(Math.max(0,Math.min(a.dp(44),dy*.35f)));
                    }
                }
                break;
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_UP:
                if(dragged){
                    getChildAt(0).animate().translationY(0).setDuration(160).start();
                    boolean reload=e.getActionMasked()==MotionEvent.ACTION_UP&&e.getY()-start>a.dp(80);
                    tracking=dragged=false;
                    MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();
                    if(reload&&a.ui.update.isEnabled())a.panel.readOnly();
                    return true;
                }
                tracking=false;break;
        }
        return super.dispatchTouchEvent(e);
    }
}
