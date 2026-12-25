package dev.purplepad;

import java.util.ArrayList;
import java.util.Collections;
import java.util.regex.Pattern;

/** Visible text and formatting are kept separate. Only saved templates contain codes. */
public final class MessageDraft {
    static final int STORED_LIMIT=SecretMessage.MAX_LENGTH*13;
    private static final Pattern CODE=Pattern.compile("[&§]([0-9a-flmnor])",Pattern.CASE_INSENSITIVE);
    private final ArrayList<String> styles=new ArrayList<>();
    private final String[] keys;
    private final boolean local;
    private String text, typing;
    private int typingAt=-1;

    public static String colors(String template){return CODE.matcher(template).replaceAll("§$1");}
    static String label(String key){return Character.toUpperCase(key.charAt(0))+key.substring(1);}
    static String token(String key){return "["+label(key)+"]";}

    MessageDraft(String template,boolean local,String... keys){
        this.keys=keys;
        this.local=local;
        for(String key:keys)template=template.replace("{"+key+"}",token(key));
        var visible=new StringBuilder();
        var codes=CODE.matcher(template);
        String style="";
        for(int i=0;i<template.length();){
            if(local && codes.region(i,template.length()).lookingAt()){
                char c=Character.toLowerCase(template.charAt(i+1));
                if(c=='r')style="";
                else if(c<='f')style="&"+c;
                else if(style.indexOf(c)<0)style+="&"+c;
                i+=2;
            }else{
                visible.append(template.charAt(i++));
                styles.add(style);
            }
        }
        text=visible.toString();
    }
    String text(){return text;}
    String styleAt(int i){return i<0 || i>=styles.size()?"":styles.get(i);}
    String current(int cursor){return cursor==typingAt?typing:styleAt(Math.max(0,cursor-1));}

    void edit(String next,int cursor){
        if(next.equals(text))return;
        int start=0, oldEnd=text.length(), newEnd=next.length();
        while(start<Math.min(cursor,Math.min(oldEnd,newEnd)) && text.charAt(start)==next.charAt(start))start++;
        while(oldEnd>start && newEnd>Math.max(start,cursor) && text.charAt(oldEnd-1)==next.charAt(newEnd-1)){oldEnd--;newEnd--;}
        String style=start==typingAt?typing:oldEnd>start?styleAt(start):current(start);
        styles.subList(start,oldEnd).clear();
        styles.addAll(start,Collections.nCopies(newEnd-start,style));
        typingAt=-1;
        text=next;
    }

    void paint(int start,int end,char code){
        boolean removeBold=(start==end?current(start):styleAt(start)).contains("&l");
        if(start==end){
            typing=apply(current(start),code,removeBold);
            typingAt=start;
            return;
        }
        typingAt=-1;
        // A partial selection inside a dynamic value colors the whole value.
        for(String key:keys){
            String token=token(key);
            for(int i=text.indexOf(token);i>=0 && i<end;i=text.indexOf(token,i+token.length())){
                if(i+token.length()<=start)continue;
                start=Math.min(start,i);
                end=Math.max(end,i+token.length());
            }
        }
        for(int i=start;i<end;i++)styles.set(i,apply(styles.get(i),code,removeBold));
    }
    private static String apply(String style,char code,boolean removeBold){
        if(code=='r')return "";
        if(code=='l')return style.replace("&l","")+(removeBold?"":"&l");
        return "&"+code+(style.length()>1 && style.charAt(1)<='f'?style.substring(2):style);
    }
    String template(){
        var out=new StringBuilder();
        String previous="";
        for(int i=0;i<text.length();){
            String style=styles.get(i);
            if(!style.equals(previous)){
                if(style.isEmpty() || style.charAt(1)>'f')out.append("&r");
                out.append(style);
                previous=style;
            }
            out.append(text.charAt(i++));
        }
        String value=out.toString();
        for(String key:keys)value=value.replace(token(key),"{"+key+"}");
        return value;
    }
}
