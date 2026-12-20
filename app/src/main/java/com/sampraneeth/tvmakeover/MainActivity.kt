package com.sampraneeth.tvmakeover

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { HomeScreen() } }
}
private val ink = Color(0xFF17132B)
private val plum = Color(0xFF4B205E)
private val glass = Color(0xCC17172C)
private val titles = listOf("The Quiet Signal", "Orbit of Ash", "Paper Moons", "Northbound", "After the Rain")

@Composable private fun HomeScreen() {
    var selected by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF17152B), Color(0xFF39244C), Color(0xFF101522))))) {
        Column(Modifier.fillMaxSize().padding(start=72.dp, top=48.dp, end=72.dp, bottom=36.dp), verticalArrangement=Arrangement.spacedBy(24.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
                Text("TONIGHT", color=Color.White.copy(alpha=.72f), fontSize=22.sp, fontWeight=FontWeight.Bold, letterSpacing=3.sp)
                Text("HOME     SEARCH     APPS     SETTINGS", color=Color.White.copy(alpha=.82f), fontSize=20.sp)
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(28.dp), verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clip(RoundedCornerShape(28.dp)).background(glass).padding(34.dp), verticalArrangement=Arrangement.spacedBy(18.dp)) {
                    Text("TONIGHT’S PICK", color=Color(0xFFE0B9FF), fontSize=19.sp, fontWeight=FontWeight.Bold, letterSpacing=2.sp)
                    Text("The Quiet\nSignal", color=Color.White, fontSize=46.sp, lineHeight=50.sp, fontWeight=FontWeight.Bold)
                    Text("Mystery  •  Sci-fi  •  2025  •  IMDb ★ 8.1", color=Color.White.copy(alpha=.82f), fontSize=21.sp)
                    Text("A distant transmission draws a small research crew into an impossible mystery.", color=Color.White.copy(alpha=.78f), fontSize=20.sp, lineHeight=28.sp)
                    FocusButton("Open in Netflix", true) {}
                }
                Column(Modifier.width(350.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF725487), Color(0xFF24233C)))).padding(28.dp), verticalArrangement=Arrangement.spacedBy(16.dp)) {
                    Text("A GOOD PLACE TO START", color=Color.White.copy(alpha=.72f), fontSize=16.sp, fontWeight=FontWeight.Bold)
                    Text(titles[selected], color=Color.White, fontSize=30.sp, fontWeight=FontWeight.Bold)
                    Text("IMDb ★ 8.1\nMystery · Sci-fi", color=Color.White.copy(alpha=.84f), fontSize=20.sp, lineHeight=29.sp)
                }
            }
            Text("Top rated for you", color=Color.White, fontSize=25.sp, fontWeight=FontWeight.Bold)
            LazyRow(horizontalArrangement=Arrangement.spacedBy(16.dp), contentPadding=PaddingValues(end=8.dp)) {
                items(titles.size) { index -> PosterCard(titles[index], index==selected) { selected=index } }
            }
        }
    }
}
@Composable private fun PosterCard(title:String, active:Boolean, onClick:()->Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape=RoundedCornerShape(18.dp)
    Column(Modifier.width(185.dp).height(128.dp).clip(shape).background(Brush.linearGradient(listOf(Color(0xFF5D416E), Color(0xFF20213A)))).border(if(focused) 3.dp else 1.dp, if(focused) Color(0xFF80D8FF) else Color.White.copy(alpha=.25f), shape).onFocusChanged { focused=it.isFocused }.focusable().padding(14.dp), verticalArrangement=Arrangement.Bottom) {
        Text(title, color=Color.White, fontSize=18.sp, fontWeight=FontWeight.SemiBold)
        Text("IMDb ★ 8.1", color=Color.White.copy(alpha=.82f), fontSize=15.sp)
    }
}
@Composable private fun FocusButton(label:String, primary:Boolean, onClick:()->Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape=RoundedCornerShape(14.dp)
    Box(Modifier.clip(shape).background(if(primary) Color.White else glass).border(if(focused) 4.dp else 1.dp, if(focused) Color(0xFF69D4FF) else Color.White.copy(alpha=.3f), shape).onFocusChanged { focused=it.isFocused }.focusable().padding(horizontal=24.dp, vertical=15.dp), contentAlignment=Alignment.Center) {
        Text(label, color=if(primary) ink else Color.White, fontSize=20.sp, fontWeight=FontWeight.Bold)
    }
}
