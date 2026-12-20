package com.sampraneeth.tvmakeover
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
private enum class Page { HOME, SEARCH, DETAILS, APPS, SETTINGS }
private data class Film(val title:String,val genre:String,val rating:String,val desc:String)
private val films=listOf(Film("The Quiet Signal","Mystery · Sci-fi","8.1","A distant transmission draws a research crew into an impossible mystery."),Film("Orbit of Ash","Sci-fi · Drama","8.0","A stranded pilot discovers the truth behind a silent colony."),Film("Paper Moons","Drama · Mystery","7.9","A family returns home to uncover a story hidden for generations."),Film("Northbound","Thriller · Drama","7.8","One winter journey brings two strangers face to face with the past."),Film("After the Rain","Animation · Comedy","7.7","An unlikely team finds a new beginning in a changing city."))
private val dark=Color(0xFF17132B); private val glass=Color(0xCC17172C); private val ring=Color(0xFF69D4FF)
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{Launcher()}}}
@Composable private fun Launcher(){
 var page by remember{mutableStateOf(Page.HOME)}; var chosen by remember{mutableIntStateOf(0)}; var query by remember{mutableStateOf("")}
 BackHandler(page!=Page.HOME){page=Page.HOME}
 val ctx=LocalContext.current
 fun launch(pkg:String){runCatching{val i=ctx.packageManager.getLeanbackLaunchIntentForPackage(pkg)?:ctx.packageManager.getLaunchIntentForPackage(pkg);if(i!=null)ctx.startActivity(i)}}
 Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF17152B),Color(0xFF39244C),Color(0xFF101522))))){
 Column(Modifier.fillMaxSize().padding(horizontal=58.dp, vertical=28.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
 Text("TV  /  "+page.name,color=Color.White.copy(.75f),fontSize=18.sp,fontWeight=FontWeight.Bold)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Page.entries.forEach{Nav(it.name,page==it){page=it}}}
 }
 when(page){
 Page.HOME->Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(13.dp)){
 Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(20.dp),verticalAlignment=Alignment.CenterVertically){
 Column(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(glass).padding(26.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 Text("TONIGHT’S PICK",color=Color(0xFFE0B9FF),fontSize=18.sp,fontWeight=FontWeight.Bold)
 Text(films[chosen].title,color=Color.White,fontSize=40.sp,fontWeight=FontWeight.Bold)
 Text(films[chosen].genre+"  ·  IMDb ★ "+films[chosen].rating,color=Color.White,fontSize=20.sp)
 Text(films[chosen].desc,color=Color.White.copy(.85f),fontSize=19.sp)
 Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){Action("Open in Netflix",true){launch("com.netflix.ninja")};Action("Details",false){page=Page.DETAILS}}
 }
 Column(Modifier.width(290.dp).clip(RoundedCornerShape(24.dp)).background(glass).padding(23.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 Text("A GOOD PLACE TO START",color=Color.White.copy(.8f),fontSize=16.sp);Text(films[chosen].title,color=Color.White,fontSize=26.sp,fontWeight=FontWeight.Bold);Text("IMDb ★ "+films[chosen].rating+"\n"+films[chosen].genre,color=Color.White,fontSize=19.sp)
 }
 }
 Text("Top rated for you",color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold)
 LazyRow(horizontalArrangement=Arrangement.spacedBy(13.dp)){items(films.indices.toList()){n->Card(films[n]){chosen=n;page=Page.DETAILS}}}
 }
 Page.SEARCH->Column(Modifier.fillMaxSize().padding(top=24.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
 Text("Find a film",color=Color.White,fontSize=38.sp,fontWeight=FontWeight.Bold)
 BasicTextField(query,{query=it},singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(color=Color.White,fontSize=23.sp),modifier=Modifier.fillMaxWidth(.7f).clip(RoundedCornerShape(15.dp)).background(glass).padding(18.dp).focusable(),decorationBox={inner->if(query.isEmpty())Text("Search title or genre",color=Color.White.copy(.6f),fontSize=23.sp);inner()})
 Text("Use the TV keyboard to type.",color=Color.White.copy(.7f),fontSize=18.sp)
 LazyRow(horizontalArrangement=Arrangement.spacedBy(13.dp)){items(films.filter{it.title.contains(query,true)||it.genre.contains(query,true)}){f->Card(f){chosen=films.indexOf(f);page=Page.DETAILS}}}
 }
 Page.DETAILS->Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(25.dp),verticalAlignment=Alignment.CenterVertically){
 Column(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(glass).padding(28.dp),verticalArrangement=Arrangement.spacedBy(15.dp)){
 Text("MOVIE DETAILS",color=Color(0xFFE0B9FF),fontSize=18.sp,fontWeight=FontWeight.Bold)
 Text(films[chosen].title,color=Color.White,fontSize=40.sp,fontWeight=FontWeight.Bold)
 Text(films[chosen].genre+" · IMDb ★ "+films[chosen].rating,color=Color.White,fontSize=21.sp)
 Text(films[chosen].desc,color=Color.White,fontSize=20.sp)
 Action("Open in Netflix",true){launch("com.netflix.ninja")}
 Text("Netflix may open without selecting this title.",color=Color.White.copy(.65f),fontSize=16.sp)
 }
 Box(Modifier.width(260.dp).height(350.dp).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Color(0xFF734B81),Color(0xFF222139)))),contentAlignment=Alignment.Center){Text(films[chosen].title,color=Color.White,fontSize=28.sp,fontWeight=FontWeight.Bold)}
 }
 Page.APPS->{
 val apps=remember{runCatching{ctx.packageManager.getInstalledApplications(0).filter{ctx.packageManager.getLaunchIntentForPackage(it.packageName)!=null}.map{it.packageName to ctx.packageManager.getApplicationLabel(it).toString()}.sortedBy{it.second.lowercase()}}.getOrDefault(emptyList())}
 Column(Modifier.fillMaxSize().padding(top=20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){Text("Your apps",color=Color.White,fontSize=36.sp,fontWeight=FontWeight.Bold);Text("Choose an app to open. Removal requires a separate reviewed ADB step.",color=Color.White.copy(.75f),fontSize=18.sp);LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){items(apps){(pkg,name)->Action(name,false){launch(pkg)}}}}
 }
 Page.SETTINGS->Column(Modifier.fillMaxSize().padding(top=20.dp),verticalArrangement=Arrangement.spacedBy(15.dp)){
 Text("Settings",color=Color.White,fontSize=36.sp,fontWeight=FontWeight.Bold)
 Text("Movie picks · IMDb 7.5+ · at least 200 votes",color=Color.White,fontSize=20.sp)
 Text("Genres · thriller, mystery, sci-fi, drama, comedy, animation",color=Color.White,fontSize=19.sp)
 Text("Languages · English, Telugu, Hindi, Malayalam, Tamil, Kannada, Spanish",color=Color.White,fontSize=19.sp)
 Text("API keys stay local and out of this public repository.",color=Color.White.copy(.75f),fontSize=18.sp)
 }
 }
 }
 }
}
@Composable private fun Nav(label:String,active:Boolean,onClick:()->Unit)=Action(label,active,onClick)
@Composable private fun Action(label:String,primary:Boolean,onClick:()->Unit){var focused by remember{mutableStateOf(false)};val shape=RoundedCornerShape(13.dp);Box(Modifier.clip(shape).background(if(primary)Color.White else glass).border(if(focused)4.dp else 1.dp,if(focused)ring else Color.White.copy(.3f),shape).onFocusChanged{focused=it.isFocused}.clickable{onClick()}.focusable().padding(horizontal=17.dp,vertical=11.dp),contentAlignment=Alignment.Center){Text(label,color=if(primary)dark else Color.White,fontSize=17.sp,fontWeight=FontWeight.Bold)}}
@Composable private fun Card(f:Film,onClick:()->Unit){var focused by remember{mutableStateOf(false)};val shape=RoundedCornerShape(16.dp);Column(Modifier.width(185.dp).height(120.dp).clip(shape).background(Brush.linearGradient(listOf(Color(0xFF5D416E),Color(0xFF20213A)))).border(if(focused)4.dp else 1.dp,if(focused)ring else Color.White.copy(.25f),shape).onFocusChanged{focused=it.isFocused}.clickable{onClick()}.focusable().padding(12.dp),verticalArrangement=Arrangement.Bottom){Text(f.title,color=Color.White,fontSize=17.sp,fontWeight=FontWeight.SemiBold);Text("IMDb ★ "+f.rating,color=Color.White.copy(.85f),fontSize=15.sp)}}
