const fs=require('fs'),vm=require('vm'),path=require('path'),assert=require('assert');
const load=x=>fs.readFileSync(path.join(__dirname,x),'utf8'),extract=load('extract-page.js'),select=load('extract-selection.js'),apply=load('apply-prefix.js');
let checks=0;function check(x,msg){assert(x,msg);checks++}
const defaults={display:'block',visibility:'visible',opacity:'1',contentVisibility:'visible',overflowX:'visible',overflowY:'visible',clip:'auto',position:'static'};
function elem(tag,attrs={},style={},rect={left:0,top:0,right:600,bottom:500,width:600,height:500}){return {tagName:tag,attrs,style:{...defaults,...style},rect,childNodes:[],nodeType:1,parentElement:null,parentNode:null,hasAttribute(k){return k in attrs},getAttribute(k){return attrs[k]||null},getBoundingClientRect(){return rect}}}
function add(p,n){const prev=p.childNodes.at(-1);n.previousSibling=prev||null;n.parentNode=p;n.parentElement=p;p.childNodes.push(n);return n;}
function text(p,value,rect={left:10,right:210,top:10,bottom:30,width:200,height:20}){return add(p,{nodeType:3,nodeValue:value,rect,get length(){return this.nodeValue.length}})}
const body=elem('BODY'),p=add(body,elem('P')), pub=text(p,'Visible public text');text(add(body,elem('P')),'Second visible text');
text(add(body,elem('FORM')),'FORM_SECRET');text(add(body,elem('INPUT')),'FIELD_SECRET');text(add(body,elem('TEXTAREA')),'TEXTAREA_SECRET');text(add(body,elem('INPUT',{type:'password'})),'PASSWORD_SECRET');
text(add(body,elem('DIV',{contenteditable:'true'})),'EDITABLE_SECRET');text(add(body,elem('DIV',{'aria-hidden':'true'})),'ARIA_HIDDEN');text(add(body,elem('DIV',{hidden:''})),'ATTR_HIDDEN');
text(add(body,elem('DIV',{}, {display:'none'})),'DISPLAY_HIDDEN');text(add(body,elem('DIV',{}, {visibility:'hidden'})),'VIS_HIDDEN');text(add(body,elem('DIV',{}, {opacity:'0'})),'OPACITY_HIDDEN');
const clipped=add(body,elem('DIV',{}, {overflowY:'hidden'},{left:0,right:100,top:0,bottom:12,width:100,height:12}));text(clipped,'CLIPPED_HIDDEN',{left:0,right:40,top:50,bottom:70,width:40,height:20});
text(add(body,elem('P')),'OFFSCREEN_HIDDEN',{left:10,right:50,top:1000,bottom:1020,width:40,height:20});
body.contains=n=>{while(n){if(n===body)return true;n=n.parentNode}return false};
let selection=null;
const doc={body,createTreeWalker(){let all=[];function walk(n){if(n.nodeType===3)all.push(n);else n.childNodes.forEach(walk)}walk(body);let i=0;return {nextNode(){return all[i++]||null}}},createRange(){let n;return{setStart(node){n=node},setEnd(){},getClientRects(){return [n.rect]}}}};
const ctx={document:doc,window:{innerHeight:500,innerWidth:600,getSelection(){return selection}},NodeFilter:{SHOW_TEXT:4},location:{href:'https://fixture.invalid/'},getComputedStyle:e=>e.style};
const run=s=>vm.runInNewContext(s,ctx,{timeout:1000});
let result=run(extract),all=result.rows.map(x=>x.text).join('|');check(all.includes('Visible public text')&&all.includes('Second visible text'),'visible text accepted');
for(const secret of ['FORM_SECRET','FIELD_SECRET','TEXTAREA_SECRET','PASSWORD_SECRET','EDITABLE_SECRET','ARIA_HIDDEN','ATTR_HIDDEN','DISPLAY_HIDDEN','VIS_HIDDEN','OPACITY_HIDDEN','CLIPPED_HIDDEN','OFFSCREEN_HIDDEN'])check(!all.includes(secret),'exclude '+secret);
selection={rangeCount:1,isCollapsed:false,getRangeAt(){return {commonAncestorContainer:pub,startContainer:pub,endContainer:pub,startOffset:0,endOffset:7,intersectsNode:n=>n===pub}}};
let s=run(select);check(s.rows.length===1&&s.rows[0].text.slice(s.rows[0].start,s.rows[0].end)==='Visible','explicit selection slice');
const row=result.rows[0],translated='<img src=bad onerror=alert(1)>中文',data=JSON.stringify([{path:row.path,from:row.text,to:translated}]);
check(run(apply+JSON.stringify('https://other.invalid')+','+data+',false)').length===0,'stale URL rejected');
check(run(apply+JSON.stringify(result.url)+','+data+',false)').length===1&&pub.nodeValue===translated,'text replacement only');
pub.rect={left:1,right:80,top:1000,bottom:1020,width:79,height:20};const restore=JSON.stringify([{path:row.path,from:translated,to:row.text}]);check(run(apply+JSON.stringify(result.url)+','+restore+',true)').length===1&&pub.nodeValue===row.text,'offscreen restoration');
pub.nodeValue='changed';check(run(apply+JSON.stringify(result.url)+','+data+',false)').length===0&&pub.nodeValue==='changed','changed original not overwritten');
console.log(checks+' mock DOM JavaScript checks passed (not real Chromium/WebView)');
