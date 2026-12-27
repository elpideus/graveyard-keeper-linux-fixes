// Usage: patch <original Assembly-CSharp.dll> <output> <Managed folder>
using System; using System.Linq; using Mono.Cecil; using Mono.Cecil.Cil;
class P { static void Main(string[] a){
 var r=new DefaultAssemblyResolver(); r.AddSearchDirectory(a[2]);
 var mod=ModuleDefinition.ReadModule(a[0], new ReaderParameters{AssemblyResolver=r});
 MethodDefinition M(string t,string n)=>mod.Types.Single(x=>x.Name==t).Methods.Single(x=>x.Name==n);
 bool R(Instruction i,float v)=>i.OpCode==OpCodes.Ldc_R4 && (float)i.Operand==v;
 bool I(Instruction i,int v)=>i.OpCode==OpCodes.Ldc_I4 && (int)i.Operand==v;
 // 1. allow resolutions above 2560x1440
 var res=M("ResolutionConfig","GetResolutionConfigOrNull").Body.Instructions;
 res.Single(i=>I(i,1440)&&i.Next.OpCode.FlowControl==FlowControl.Cond_Branch).Operand=4320;
 res.Single(i=>I(i,2560)).Operand=10240;
 // 2. haze: 10 columns of tiles instead of 6
 var init=M("FogObject","InitFog").Body.Instructions.Single(i=>i.OpCode==OpCodes.Ldc_I4_6); init.OpCode=OpCodes.Ldc_I4_S; init.Operand=(sbyte)10;
 M("FogObject","Update").Body.Instructions.Single(i=>R(i,6f)&&i.Next.OpCode==OpCodes.Ldsfld).Operand=10f;
 M("FogObject",".ctor").Body.Instructions.Single(i=>R(i,36f)).Operand=60f;
 // 3. title screen: zoom the art to cover wide screens. size = Min(h/192, 13.9*h/w)
 var cam=M("TitleScreenCamera","Update"); var body=cam.Body; var il=body.GetILProcessor();
 var h=(MethodReference)body.Instructions[0].Operand;
 var w=mod.GetMemberReferences().OfType<MethodReference>().First(x=>x.Name=="get_width"&&x.DeclaringType.Name=="Screen");
 var min=mod.GetMemberReferences().OfType<MethodReference>().First(x=>x.Name=="Min"&&x.DeclaringType.Name=="Mathf"&&x.Parameters.Count==2&&x.ReturnType.Name=="Single");
 var store=body.Instructions.First(i=>i.OpCode==OpCodes.Stloc_0);
 foreach(var i in new[]{il.Create(OpCodes.Call,h),il.Create(OpCodes.Conv_R4),il.Create(OpCodes.Ldc_R4,13.9f),il.Create(OpCodes.Mul),il.Create(OpCodes.Call,w),il.Create(OpCodes.Conv_R4),il.Create(OpCodes.Div),il.Create(OpCodes.Call,min)}) il.InsertBefore(store,i);
 // 4. widen the wind overlay whenever the screen size changes
 var wide=ModuleDefinition.ReadModule(System.IO.Path.Combine(System.AppDomain.CurrentDomain.BaseDirectory,"GkWide.dll"));
 var fit=mod.ImportReference(wide.Types.Single(t=>t.Name=="GkWide").Methods.Single(m=>m.Name=="Fit"));
 var sc=M("MainGame","OnScreenSizeChanged").Body; var p=sc.GetILProcessor(); var first=sc.Instructions[0];
 foreach(var i in new[]{p.Create(OpCodes.Ldarg_1),p.Create(OpCodes.Ldarg_2),p.Create(OpCodes.Call,fit)}) p.InsertBefore(first,i);
 // 5. add the screen's own resolutions to the options list
 var add=mod.ImportReference(wide.Types.Single(t=>t.Name=="GkWide").Methods.Single(m=>m.Name=="Resolutions"));
 var list=M("ResolutionConfig","InitResolutions").Body; var lp=list.GetILProcessor();
 lp.InsertAfter(list.Instructions.Single(i=>i.OpCode==OpCodes.Call&&((MethodReference)i.Operand).Name=="get_resolutions"),lp.Create(OpCodes.Call,add));
 mod.Write(a[1]); Console.WriteLine("patched"); } }
