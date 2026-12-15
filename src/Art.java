package dev.reviva.robot;
import android.graphics.*;
import android.view.View;
final class Art extends View {
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final int symbol;
    int tint,level=-1;
    Art(Main a,int symbol,int tint){super(a);this.symbol=symbol;this.tint=tint;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    void line(Canvas c,float... xy){
        Path path=new Path();path.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);
        c.drawPath(path,p);
    }
    void disk(Canvas c,int color,float radius){
        p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawCircle(0,0,radius,p);
    }
    void stroke(int color,float width){
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setColor(color);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
    }
    protected void onDraw(Canvas c){
        float size=symbol==5?224:28;
        float scale=Math.min(getWidth(),getHeight())/size;
        c.translate(getWidth()/2f,getHeight()/2f);c.scale(scale,scale);
        stroke(tint,1.9f);
        switch(symbol){
            case 0:line(c,-9,-2,0,-10,9,-2,9,9,3,9,3,2,-3,2,-3,9,-9,9,-9,-2);break;
            case 1:
                for(int i=0;i<3;i++){
                    int x=i==1?4:-4,y=i*7-7;
                    c.drawLine(-10,y,x-2,y,p);c.drawLine(x+2,y,10,y,p);c.drawCircle(x,y,2.5f,p);
                }break;
            case 2:c.drawArc(-9,-9,9,9,212,300,false,p);line(c,-10,-9,-9,-3,-3,-5);line(c,0,-5,0,0,4,3);break;
            case 3:c.drawRoundRect(-9,-7,9,10,3,3,p);line(c,-9,-2,9,-2);line(c,-5,-10,-5,-5);line(c,5,-10,5,-5);line(c,-4,4,-1,7,5,1);break;
            case 4:c.drawCircle(0,0,7.6f,p);c.drawCircle(0,0,3,p);for(int i=0;i<8;i++){c.rotate(45);c.drawLine(0,8,0,10,p);}break;
            case 5:
                stroke(0x448faab0,5);c.drawArc(-105,-105,105,105,125,290,false,p);
                if(level>=0){stroke(tint,5);c.drawArc(-105,-105,105,105,125,2.9f*level,false,p);}
                c.translate(0,5);disk(c,0x2083aeb4,91);c.translate(0,-5);
                disk(c,0xff101d26,89);stroke(0xff515f6b,2);c.drawArc(-86,-86,86,86,195,150,false,p);
                p.setShader(new LinearGradient(-54,-80,57,79,0xfff7fafb,0xffaabcc4,Shader.TileMode.CLAMP));
                disk(c,0xffffffff,81);p.setShader(null);
                stroke(0xff738791,1);c.drawCircle(0,0,76,p);line(c,-75,7,75,7);
                p.setStyle(Paint.Style.FILL);p.setColor(0xff213340);c.drawRoundRect(-26,-60,26,-40,10,10,p);
                stroke(0xff99b4bf,1.5f);c.drawCircle(-11,-50,5,p);c.drawCircle(11,-50,5,p);
                stroke(0xff8197a0,2);for(int i=-2;i<=2;i++)c.drawLine(i*6,47,i*6,55,p);
                stroke(0xff4d6572,2);line(c,-10,26,-5,21,0,26,5,21,10,26);
        }
    }
}
