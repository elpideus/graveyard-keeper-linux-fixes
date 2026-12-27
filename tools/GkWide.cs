using System;
using System.Collections.Generic;
using UnityEngine;
public static class GkWide {
 // The wind overlay is a sprite on the camera, sized for about 16:9. Widen it on wider screens.
 public static void Fit(int w,int h){ if(w<=0) w=Screen.width; if(h<=0) h=Screen.height;
  foreach(var c in Camera.allCameras){ var t=c.transform.Find("Wind/wind sprite"); if(t==null) continue;
   var s=t.localScale; s.x=2672f*Mathf.Max(1f,(float)w/h/1.8f); t.localScale=s; } }

 // The game lists only the modes the display reports, which on some systems (DroidDeck) leaves out
 // the screen's own size. Add it, the current and launch sizes, and smaller sizes of the same shape.
 public static Resolution[] Resolutions(Resolution[] real){
  var list=new List<Resolution>(real); int sw=Display.main.systemWidth, sh=Display.main.systemHeight;
  Add(list,sw,sh); Add(list,Screen.width,Screen.height); Add(list,Screen.currentResolution.width,Screen.currentResolution.height);
  if(sw>0 && sh>0) foreach(var h in new[]{720,900,1080}) if(h<sh) Add(list,2*Mathf.RoundToInt(h*(float)sw/sh/2f),h);
  var args=Environment.GetCommandLineArgs(); int aw=0,ah=0;
  for(int i=0;i+1<args.Length;i++){ if(args[i]=="-screen-width") int.TryParse(args[i+1],out aw); if(args[i]=="-screen-height") int.TryParse(args[i+1],out ah); }
  Add(list,aw,ah);
  list.Sort((a,b)=>a.width!=b.width?a.width-b.width:a.height-b.height); return list.ToArray(); }
 static void Add(List<Resolution> list,int w,int h){ if(w<640||h<360) return;
  foreach(var r in list) if(r.width==w&&r.height==h) return;
  var n=new Resolution(); n.width=w; n.height=h; n.refreshRate=60; list.Add(n); } }
