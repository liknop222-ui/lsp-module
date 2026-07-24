import * as THREE from 'three';
import { UnrealBloomPass } from 'three/addons/postprocessing/UnrealBloomPass.js';
import { EffectComposer } from 'three/addons/postprocessing/EffectComposer.js';
import { RenderPass } from 'three/addons/postprocessing/RenderPass.js';
import { ShaderPass } from 'three/addons/postprocessing/ShaderPass.js';

// ========== 网络配置 ==========
const API = '/api/';
let authToken = localStorage.getItem('token') || '';
let myUser = null;
let currentRoom = null;
let onlinePlayers = {};
let lastChatId = 0;
let remoteWorldUpdates = [];

function showToast(msg) {
  const t = document.getElementById('toast');
  t.textContent = msg; t.style.opacity = 1;
  setTimeout(() => t.style.opacity = 0, 2000);
}

async function apiCall(route, body = null, method = null) {
  const opts = { headers: { 'Content-Type': 'application/json' } };
  if (authToken) opts.headers['Authorization'] = 'Bearer ' + authToken;
  if (body) { opts.method = method || 'POST'; opts.body = JSON.stringify(body); }
  else if (method) opts.method = method;
  else opts.method = 'GET';
  const res = await fetch(API + route, opts);
  const json = await res.json();
  if (!json.success && json.error) throw new Error(json.error);
  return json;
}

// ========== UI 面板系统 ==========
const overlay = document.getElementById('overlay');
function showPanel(html) { overlay.innerHTML = '<div class="panel">' + html + '</div>'; overlay.style.display = 'flex'; }
function hidePanel() { overlay.style.display = 'none'; overlay.innerHTML = ''; }
window._tab = 'login';

document.getElementById('menuBtn').addEventListener('click', () => {
  if (overlay.style.display === 'flex') { hidePanel(); return; }
  if (!authToken) { showLoginPanel(); return; }
  showMainMenu();
});

function showLoginPanel() {
  showPanel(`<h2>方块联机</h2>
    <div class="tabs"><button class="${window._tab==='login'?'active':''}" id="tabL">登录</button><button class="${window._tab==='reg'?'active':''}" id="tabR">注册</button></div>
    ${window._tab==='reg'?'<form id="authForm"><h3>注册新账号</h3><input name="username" placeholder="用户名 (2-16字)"><input name="password" type="password" placeholder="密码 (至少6位)"><button type="submit" class="btn-blue">注册</button></form>':
    '<form id="authForm"><h3>登录已有账号</h3><input name="username" placeholder="用户名"><input name="password" type="password" placeholder="密码"><button type="submit" class="btn-blue">登录</button></form>'}
    <button class="btn-orange" id="guestBtn">游客登录</button>`);
  document.getElementById('tabL').onclick = () => { window._tab = 'login'; showLoginPanel(); };
  document.getElementById('tabR').onclick = () => { window._tab = 'reg'; showLoginPanel(); };
  document.getElementById('authForm').addEventListener('submit', async e => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      const route = window._tab === 'reg' ? 'user/register' : 'user/login';
      const data = await apiCall(route, { username: fd.get('username'), password: fd.get('password') });
      authToken = data.token || data.user?.token;
      myUser = data.user || data;
      if (authToken) localStorage.setItem('token', authToken);
      showToast('欢迎，' + myUser.username + '！');
      hidePanel();
      initGameWorld();
    } catch (err) { showToast(err.message); }
  });
  document.getElementById('guestBtn').onclick = async () => {
    try { const data = await apiCall('user/guest', {}); authToken = data.token; myUser = data.user; localStorage.setItem('token', authToken); showToast('游客登录成功！'); hidePanel(); initGameWorld(); } catch (err) { showToast(err.message); }
  };
}

function showMainMenu() {
  showPanel(`<h2>方块联机</h2><p style="font-size:14px;color:#4fc3f7;margin-bottom:10px">👤 ${myUser.username} | Lv.${myUser.level}</p>
    <div class="tabs"><button class="active" id="tabRooms">房间大厅</button><button id="tabCreate">创建房间</button></div>
    <div id="menuContent"></div>
    <button class="btn-gray" style="margin-top:8px" id="leaveBtn">离开当前房间</button>
    <button class="btn-red" style="margin-top:4px" id="logoutBtn">退出登录</button>`);
  document.getElementById('tabRooms').onclick = () => { loadRoomList(); document.getElementById('tabRooms').classList.add('active'); document.getElementById('tabCreate').classList.remove('active'); };
  document.getElementById('tabCreate').onclick = () => { showCreateRoom(); document.getElementById('tabCreate').classList.add('active'); document.getElementById('tabRooms').classList.remove('active'); };
  document.getElementById('logoutBtn').onclick = () => { authToken = ''; myUser = null; localStorage.removeItem('token'); hidePanel(); showToast('已登出'); };
  document.getElementById('leaveBtn').onclick = async () => {
    if (currentRoom) { try { await apiCall('room/leave', { room_id: currentRoom.id }); } catch(e) {} currentRoom = null; onlinePlayers = {}; }
    hidePanel(); showToast('已离开房间');
  };
  loadRoomList();
}

async function loadRoomList() {
  try {
    const data = await apiCall('room/list');
    let html = '<h3>公开房间</h3><div id="roomList">';
    if (!data.rooms || data.rooms.length === 0) html += '<p style="color:#888">暂无公开房间</p>';
    else data.rooms.forEach(r => {
      html += `<div class="room-item" onclick="window._joinByCode('${r.room_code}')"><div><div class="code">${r.room_code}</div><small>${r.room_name} · ${r.game_mode}</small></div><div class="label-pill">${r.current_players}/${r.max_players}人</div></div>`;
    });
    html += '</div><div style="margin-top:8px"><input id="codeInput" placeholder="输入6位房间号" maxlength="6" style="text-transform:uppercase;letter-spacing:4px;font-size:18px;text-align:center"><button class="btn-green" id="quickJoinBtn">加入房间</button></div>';
    document.getElementById('menuContent').innerHTML = html;
    document.getElementById('quickJoinBtn').onclick = () => joinRoomByCode(document.getElementById('codeInput').value);
  } catch (err) { document.getElementById('menuContent').innerHTML = '<p style="color:red">加载失败</p>'; }
}

function showCreateRoom() {
  document.getElementById('menuContent').innerHTML = `<h3>创建新房间</h3><input id="newRoomName" placeholder="房间名称" value="新房间"><select id="newGameMode" style="width:100%;padding:10px;margin:6px 0;border-radius:8px;border:2px solid #555;background:#1a1a2e;color:#eee;font-size:15px"><option value="creative">创造模式</option><option value="survival">生存模式</option><option value="battle">对战模式</option><option value="race">竞速模式</option><option value="parkour">跑酷模式</option><option value="build">建造模式</option></select><label style="font-size:13px;color:#aaa;display:flex;align-items:center;gap:8px"><input type="checkbox" id="isPublic" checked> 公开房间</label><button class="btn-blue" id="createRoomBtn">创建房间</button>`;
  document.getElementById('createRoomBtn').onclick = async () => {
    try {
      const data = await apiCall('room/create', { room_name: document.getElementById('newRoomName').value, game_mode: document.getElementById('newGameMode').value, is_public: document.getElementById('isPublic').checked ? 1 : 0 });
      currentRoom = data.room;
      hidePanel();
      showToast('房间创建成功！房号：' + currentRoom.room_code);
      initGameWorld();
    } catch (err) { showToast(err.message); }
  };
}

async function joinRoomByCode(code) {
  if (!code || code.length !== 6) { showToast('请输入6位房间号'); return; }
  try {
    const data = await apiCall('room/join', { room_code: code.toUpperCase() });
    currentRoom = data.room;
    hidePanel();
    showToast('已加入房间：' + currentRoom.room_code);
    initGameWorld();
  } catch (err) { showToast(err.message); }
}
window._joinByCode = joinRoomByCode;

// ========== 3D 引擎初始化 ==========
let scene, camera, renderer, composer;
let player, playerMesh, playerGroup;
let instancedMeshes, worldData, generatedColumns;
let tntObjects, debrisList, fallingTrees;
let spawnX, spawnZ;
let isFirstPerson = false, curCam, curLook;
let isMobile = /Android|iPhone|iPad|iPod/i.test(navigator.userAgent);
let gameLoopRunning = false, gameLoopId = null;

const TERRAIN_SEED = Math.random() * 10000;
const RENDER_RADIUS = 22;
const TNT_FUSE_TIME = 5.0;
const EXPLOSION_RADIUS = 4.2;
const BEDROCK_Y = 0;
const MAX_INSTANCES = 35000;
const playerRadius = 0.4;
const SYNC_INTERVAL = 50;

const blockTypes = ['grass','dirt','stone','wood','leaves','bedrock'];

const loader = new THREE.TextureLoader();
const textures = { wood:null, leaves:null, dirt:null, stone:null, grass:null, bedrock:null, tnt_side:null, tnt_top:null, tnt_bottom:null };
const texFiles = { wood:'mt4.jpg', leaves:'sy.jpg', dirt:'nt.jpg', stone:'st.jpg', grass:'cfk.jpg', bedrock:'bedrock.jpg', tnt_side:'tnt_side.jpg', tnt_top:'tnt_top.jpg', tnt_bottom:'tnt_bottom.jpg' };
let tntTexturesReady = false;

function init3DEngine() {
  scene = new THREE.Scene();
  scene.background = new THREE.Color(0x87CEEB);
  scene.fog = new THREE.Fog(0x87CEEB, RENDER_RADIUS*0.5, RENDER_RADIUS*0.9);
  
  camera = new THREE.PerspectiveCamera(70, innerWidth/innerHeight, 0.3, 200);
  camera.position.set(0, 13, 5);
  
  renderer = new THREE.WebGLRenderer({ antialias:true, powerPreference:'high-performance' });
  renderer.setSize(innerWidth, innerHeight);
  renderer.setPixelRatio(Math.min(devicePixelRatio, 2.5));
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = THREE.PCFSoftShadowMap;
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.45;
  document.getElementById('game-container').appendChild(renderer.domElement);
  renderer.domElement.style.touchAction = 'none';
  
  composer = new EffectComposer(renderer);
  composer.addPass(new RenderPass(scene, camera));
  composer.addPass(new UnrealBloomPass(new THREE.Vector2(innerWidth, innerHeight), 1.0, 0.3, 0.85));
  const colorPass = new ShaderPass({
    uniforms:{ tDiffuse:{value:null}, saturation:{value:1.15}, vibrance:{value:0.25}, contrast:{value:1.1}, brightness:{value:0.02}, temperature:{value:0.95}, tint:{value:1.04} },
    vertexShader:'varying vec2 vUv; void main() { vUv=uv; gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.0); }',
    fragmentShader:'uniform sampler2D tDiffuse; uniform float saturation,vibrance,contrast,brightness,temperature,tint; varying vec2 vUv; vec3 adj(vec3 c){c.r*=temperature;c.b*=tint;float mx=max(c.r,max(c.g,c.b)),mn=min(c.r,min(c.g,c.b));c+=(c-vec3(dot(vec3(1.0),c)/3.0))*vibrance*(1.0-(mx-mn));float g=dot(c,vec3(0.299,0.587,0.114));c=mix(vec3(g),c,saturation);return(c-0.5)*contrast+0.5+brightness;} void main(){vec4 col=texture2D(tDiffuse,vUv);col.rgb=adj(col.rgb);gl_FragColor=col;}'
  });
  colorPass.renderToScreen = true;
  composer.addPass(colorPass);
  
  scene.add(new THREE.AmbientLight(0x99bbdd, 0.85));
  scene.add(new THREE.HemisphereLight(0xffeedd, 0x404860, 0.48));
  const sun = new THREE.DirectionalLight(0xfff5e6, 0.75);
  sun.position.set(80,42,35); sun.castShadow=sun.receiveShadow=true;
  sun.shadow.mapSize.width=4096; sun.shadow.mapSize.height=4096;
  sun.shadow.camera.near=1; sun.shadow.camera.far=500;
  sun.shadow.camera.left=-200; sun.shadow.camera.right=200;
  sun.shadow.camera.top=200; sun.shadow.camera.bottom=-100;
  scene.add(sun);
  const fill = new THREE.DirectionalLight(0xc4d8f0, 0.4); fill.position.set(-35,28,-25); scene.add(fill);
  scene.add(new THREE.PointLight(0x88aaff,0.3).position.set(0,20,-15));
  
  const skyGeom = new THREE.SphereGeometry(150,32,32);
  const skyMat = new THREE.ShaderMaterial({
    uniforms:{ topColor:{value:new THREE.Color(0x3388ff)}, bottomColor:{value:new THREE.Color(0x99ccee)}, offset:{value:50}, exponent:{value:0.5} },
    vertexShader:'varying vec3 vW; void main(){vec4 w=modelMatrix*vec4(position,1.0);vW=w.xyz;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.0);}',
    fragmentShader:'uniform vec3 topColor,bottomColor; uniform float offset,exponent; varying vec3 vW; void main(){float h=normalize(vW+offset).y;gl_FragColor=vec4(mix(bottomColor,topColor,max(pow(max(h,0.0),exponent),0.0)),1.0);}',
    side:THREE.BackSide, depthWrite:false
  });
  scene.add(new THREE.Mesh(skyGeom, skyMat));
}

// ========== 地形系统 ==========
function terrainNoise(x,z) {
  const s = TERRAIN_SEED;
  return Math.sin(x*0.01+z*0.012+s*0.1)*12+Math.cos(x*0.04-z*0.05+s*0.3)*7+Math.sin(x*0.08+z*0.07+s*0.5)*3.5+Math.cos(x*0.15+s*0.7)*Math.sin(z*0.15+s*0.9)*1.8;
}
function getTerrainHeight(x,z) { return Math.max(1, Math.floor(terrainNoise(x,z)+5)); }
function hash(x,z) { let h=x*374761393+z*668265263; h=(h^(h>>13))*1274126177; return (h^(h>>16))/2147483648; }
function getBlockKey(x,y,z) { return Math.floor(x)+','+Math.floor(y)+','+Math.floor(z); }
function shouldHaveTree(x,z) { if (Math.abs(x-spawnX)<6&&Math.abs(z-spawnZ)<6) return false; return getTerrainHeight(x,z)>5 && hash(x,z)<0.05; }

function generateColumn(x,z) {
  const key = x+','+z; if (generatedColumns.has(key)) return; generatedColumns.add(key);
  const h = getTerrainHeight(x,z);
  for (let y=BEDROCK_Y; y<=h; y++) {
    worldData.set(getBlockKey(x,y,z), y===BEDROCK_Y?'bedrock':(y===h?'grass':(y>=h-3?'dirt':'stone')));
  }
  if (shouldHaveTree(x,z)) {
    const ty=h+1;
    for (let i=0;i<4;i++) worldData.set(getBlockKey(x,ty+i,z),'wood');
    const ls=ty+3;
    for (let dy=0;dy<3;dy++) { const r=dy<2?2:1; for (let dx=-r;dx<=r;dx++) for (let dz=-r;dz<=r;dz++) {
      if (dx===0&&dz===0&&dy<2) continue;
      if (Math.abs(dx)===2&&Math.abs(dz)===2&&hash(x+dx,z+dz)>0.4) continue;
      const k = getBlockKey(x+dx,ls+dy,z+dz); if (!worldData.has(k)) worldData.set(k,'leaves');
    }}
  }
}

function findSpawnPoint() {
  let best=null, bestScore=-Infinity;
  for (let x=-20;x<=20;x++) for (let z=-20;z<=20;z++) {
    const h = getTerrainHeight(x,z); if (h<8) continue;
    const v = Math.abs(getTerrainHeight(x+1,z)-h)+Math.abs(getTerrainHeight(x-1,z)-h)+Math.abs(getTerrainHeight(x,z+1)-h)+Math.abs(getTerrainHeight(x,z-1)-h);
    if (v<2) continue;
    const score=h*2+v; if (score>bestScore){bestScore=score;best={x,z,h};}
  }
  return best||{x:0,z:0,h:getTerrainHeight(0,0)};
}

function getBlock(x,y,z) {
  if (!generatedColumns.has(Math.floor(x)+','+Math.floor(z))) generateColumn(Math.floor(x),Math.floor(z));
  return worldData.get(getBlockKey(x,y,z))||null;
}

function isBlockExposed(x,y,z) {
  return !worldData.has(getBlockKey(x+1,y,z))||!worldData.has(getBlockKey(x-1,y,z))||!worldData.has(getBlockKey(x,y+1,z))||!worldData.has(getBlockKey(x,y-1,z))||!worldData.has(getBlockKey(x,y,z+1))||!worldData.has(getBlockKey(x,y,z-1));
}

function updateVisibleBlocks() {
  const px=player.position.x, py=player.position.y, pz=player.position.z;
  const mx=Math.floor(px)-RENDER_RADIUS, Mx=Math.floor(px)+RENDER_RADIUS;
  const my=Math.max(0,Math.floor(py)-RENDER_RADIUS), My=Math.floor(py)+RENDER_RADIUS;
  const mz=Math.floor(pz)-RENDER_RADIUS, Mz=Math.floor(pz)+RENDER_RADIUS;
  for (let x=mx;x<=Mx;x++) for (let z=mz;z<=Mz;z++) generateColumn(x,z);
  const lists={}; blockTypes.forEach(t=>lists[t]=[]);
  for (let x=mx;x<=Mx;x++) for (let y=my;y<=My;y++) for (let z=mz;z<=Mz;z++) {
    const k=getBlockKey(x,y,z);
    if (worldData.has(k)&&isBlockExposed(x,y,z)) lists[worldData.get(k)].push({x:x+0.5,y:y+0.5,z:z+0.5});
  }
  const dummy=new THREE.Object3D();
  blockTypes.forEach(type=>{
    const list=lists[type], im=instancedMeshes[type];
    const cnt=Math.min(list.length,MAX_INSTANCES);
    for (let i=0;i<cnt;i++){dummy.position.set(list[i].x,list[i].y,list[i].z);dummy.updateMatrix();im.setMatrixAt(i,dummy.matrix);}
    im.count=cnt; im.instanceMatrix.needsUpdate=true; im.visible=cnt>0;
  });
  document.getElementById('blockCount').textContent='方块:'+Object.values(lists).reduce((a,b)=>a+b.length,0);
}

// ========== 碰撞系统 ==========
function sphereBlock(c,r,bx,by,bz){const cx=Math.max(bx,Math.min(c.x,bx+1)),cy=Math.max(by,Math.min(c.y,by+1)),cz=Math.max(bz,Math.min(c.z,bz+1));return(c.x-cx)**2+(c.y-cy)**2+(c.z-cz)**2<r*r;}
function resolveAllCollision(pos, radius, ignoreEntity){
  let p=pos.clone();
  for(let iter=0;iter<8;iter++){
    let any=false;
    const mx=Math.floor(p.x-radius),Mx=Math.floor(p.x+radius),my=Math.floor(p.y-radius),My=Math.floor(p.y+radius),mz=Math.floor(p.z-radius),Mz=Math.floor(p.z+radius);
    for(let x=mx;x<=Mx;x++)for(let y=my;y<=My;y++)for(let z=mz;z<=Mz;z++){
      if(!getBlock(x,y,z))continue;
      const cx=Math.max(x,Math.min(p.x,x+1)),cy=Math.max(y,Math.min(p.y,y+1)),cz=Math.max(z,Math.min(p.z,z+1));
      const dx=p.x-cx,dy=p.y-cy,dz=p.z-cz,dist=Math.sqrt(dx*dx+dy*dy+dz*dz);
      if(dist<radius&&dist>0.0001){const o=radius-dist;p.x+=dx/dist*o;p.y+=dy/dist*o;p.z+=dz/dist*o;any=true;}
      else if(dist<=0.0001){p.y+=radius;any=true;}
    }
    for(let d of debrisList){
      if(d===ignoreEntity||d.removed)continue;
      const dx=p.x-d.mesh.position.x,dy=p.y-d.mesh.position.y,dz=p.z-d.mesh.position.z;
      const dist=Math.sqrt(dx*dx+dy*dy+dz*dz),minDist=radius+d.radius;
      if(dist<minDist&&dist>0.0001){
        const overlap=minDist-dist;
        p.x+=dx/dist*overlap;p.y+=dy/dist*overlap;p.z+=dz/dist*overlap;
        if(d.landed){d.mesh.position.x-=dx/dist*overlap*0.5;d.mesh.position.y-=dy/dist*overlap*0.5;d.mesh.position.z-=dz/dist*overlap*0.5;}
        any=true;
      }
    }
    if(!any)break;
  }
  return p;
}
function checkBlockCollision(center,radius){
  const mx=Math.floor(center.x-radius),Mx=Math.floor(center.x+radius),my=Math.floor(center.y-radius),My=Math.floor(center.y+radius),mz=Math.floor(center.z-radius),Mz=Math.floor(center.z+radius);
  for(let x=mx;x<=Mx;x++)for(let y=my;y<=My;y++)for(let z=mz;z<=Mz;z++)if(getBlock(x,y,z)&&sphereBlock(center,radius,x,y,z))return true;
  return false;
}

// ========== 布娃娃角色系统 ==========
// 简化版：由长方体身体+四肢组成的角色

const PRESET_SKINS = {
  steve:  { body:0x3a5f9e, head:0xc69c6d, name:'史蒂夫' },
  alex:   { body:0x5a8f4a, head:0xd4a574, name:'爱丽丝' },
  doctor: { body:0xffffff, head:0xd4a574, name:'医生' },
  police: { body:0x1a237e, head:0xc69c6d, name:'警察' }
};

let selectedSkin = 'steve';

function createRagdollCharacter(skinName) {
  const skin = PRESET_SKINS[skinName] || PRESET_SKINS.steve;
  const group = new THREE.Group();
  
  // 身体 (躯干)
  const bodyGeom = new THREE.BoxGeometry(0.5, 0.7, 0.3);
  const bodyMat = new THREE.MeshStandardMaterial({ color: skin.body, roughness: 0.4 });
  const bodyMesh = new THREE.Mesh(bodyGeom, bodyMat);
  bodyMesh.castShadow = true;
  bodyMesh.position.y = 0.85;
  group.add(bodyMesh);
  
  // 头部
  const headGeom = new THREE.BoxGeometry(0.45, 0.45, 0.45);
  const headMat = new THREE.MeshStandardMaterial({ color: skin.head, roughness: 0.5 });
  const headMesh = new THREE.Mesh(headGeom, headMat);
  headMesh.castShadow = true;
  headMesh.position.y = 1.5;
  group.add(headMesh);
  
  // 眼睛
  const eyeGeom = new THREE.BoxGeometry(0.06, 0.08, 0.02);
  const eyeMat = new THREE.MeshBasicMaterial({ color: 0x111111 });
  const leftEye = new THREE.Mesh(eyeGeom, eyeMat);
  leftEye.position.set(-0.1, 1.55, 0.225);
  group.add(leftEye);
  const rightEye = new THREE.Mesh(eyeGeom, eyeMat);
  rightEye.position.set(0.1, 1.55, 0.225);
  group.add(rightEye);
  
  // 左腿
  const legGeom = new THREE.BoxGeometry(0.2, 0.6, 0.2);
  const legMat = new THREE.MeshStandardMaterial({ color: 0x2a3a6e, roughness: 0.5 });
  const leftLeg = new THREE.Mesh(legGeom, legMat);
  leftLeg.castShadow = true;
  leftLeg.position.set(-0.12, 0.2, 0);
  group.add(leftLeg);
  
  // 右腿
  const rightLeg = new THREE.Mesh(legGeom, legMat);
  rightLeg.castShadow = true;
  rightLeg.position.set(0.12, 0.2, 0);
  group.add(rightLeg);
  
  // 左臂
  const armGeom = new THREE.BoxGeometry(0.18, 0.55, 0.18);
  const armMat = new THREE.MeshStandardMaterial({ color: skin.head, roughness: 0.5 });
  const leftArm = new THREE.Mesh(armGeom, armMat);
  leftArm.castShadow = true;
  leftArm.position.set(-0.38, 1.05, 0);
  group.add(leftArm);
  
  // 右臂
  const rightArm = new THREE.Mesh(armGeom, armMat);
  rightArm.castShadow = true;
  rightArm.position.set(0.38, 1.05, 0);
  group.add(rightArm);
  
  group.userData = { bodyMesh, headMesh, leftLeg, rightLeg, leftArm, rightArm };
  return group;
}

function createRemotePlayerMesh(name, skinName, color) {
  const group = createRagdollCharacter(skinName || 'steve');
  group.scale.set(1, 1, 1);
  // 名字标签通过CSS处理
  return group;
}

function playerPhysics(dt) {
  player.velocity.y += -20*dt;
  const newPos = player.position.clone().add(player.velocity.clone().multiplyScalar(dt));
  const res = resolveAllCollision(newPos, player.radius, 'player');
  if(Math.abs(res.y-newPos.y)>0.01&&player.velocity.y<0){player.onGround=true;player.velocity.y=0;}
  else if(Math.abs(res.y-newPos.y)<0.001&&player.velocity.y<-0.5)player.onGround=false;
  player.position.copy(res);
  if(player.position.y<-20){player.position.set(spawnX,getTerrainHeight(spawnX,spawnZ)+3,spawnZ);player.velocity.set(0,0,0);}
  if(playerGroup)playerGroup.position.copy(player.position);
}

// ========== 摄像机 ==========
const camDist=4.2, camH=1.8;
function initCamera(){
  curCam=new THREE.Vector3();curLook=new THREE.Vector3();
  const back=new THREE.Vector3(0,0,1).applyQuaternion(new THREE.Quaternion().setFromEuler(player.euler));
  curCam.copy(player.position).add(back.multiplyScalar(camDist)).add(new THREE.Vector3(0,camH,0));
  curLook.copy(player.position).add(new THREE.Vector3(0,0.8,0));
  camera.position.copy(curCam);camera.lookAt(curLook);
}
function updateCam(dt){
  if(isFirstPerson){
    const eye=player.position.clone().add(new THREE.Vector3(0,1.3,0));
    curCam.lerp(eye,0.3);
    curLook.lerp(eye.clone().add(new THREE.Vector3(0,0,-1).applyQuaternion(new THREE.Quaternion().setFromEuler(player.euler))),0.3);
  }else{
    const back=new THREE.Vector3(0,0,1).applyQuaternion(new THREE.Quaternion().setFromEuler(player.euler));
    let ideal=player.position.clone().add(back.clone().multiplyScalar(camDist)).add(new THREE.Vector3(0,camH,0));
    if(checkBlockCollision(ideal,0.35))for(let d=camDist;d>=0.8;d-=0.25){
      const t=player.position.clone().add(back.clone().multiplyScalar(d)).add(new THREE.Vector3(0,camH,0));
      if(!checkBlockCollision(t,0.35)){ideal.copy(t);break;}
    }
    curCam.lerp(ideal,0.07);curLook.lerp(player.position.clone().add(new THREE.Vector3(0,0.8,0)),0.07);
  }
  camera.position.copy(curCam);camera.lookAt(curLook);
}

// ========== 纹理加载与InstancedMesh ==========
function loadTextures(){
  return new Promise(resolve=>{
    let loaded=0,total=Object.keys(texFiles).length;
    for(let [k,v] of Object.entries(texFiles)){
      loader.load(v,t=>{
        textures[k]=t;t.wrapS=t.wrapT=THREE.RepeatWrapping;t.magFilter=THREE.NearestFilter;t.minFilter=THREE.NearestMipmapLinearFilter;
        loaded++;if(loaded>=total){tntTexturesReady=true;resolve();}
      },undefined,()=>{loaded++;if(loaded>=total)resolve();});
    }
  });
}

function createInstancedMeshes(){
  instancedMeshes={};
  const geo=new THREE.BoxGeometry(1,1,1);
  blockTypes.forEach(type=>{
    let mat;
    if(type==='leaves'){mat=new THREE.MeshStandardMaterial({map:textures.leaves,color:0x55aa33,roughness:0.9,side:THREE.DoubleSide,alphaTest:0.5});}
    else if(type==='grass'){mat=new THREE.MeshStandardMaterial({map:textures.grass,roughness:0.7});}
    else if(type==='dirt'){mat=new THREE.MeshStandardMaterial({map:textures.dirt,roughness:0.8});}
    else if(type==='stone'){mat=new THREE.MeshStandardMaterial({map:textures.stone,roughness:0.5});}
    else if(type==='wood'){mat=new THREE.MeshStandardMaterial({map:textures.wood,roughness:0.6});}
    else if(type==='bedrock'){mat=new THREE.MeshStandardMaterial({map:textures.bedrock,roughness:0.3,color:0x444444});}
    else mat=new THREE.MeshStandardMaterial({color:0xff8800,roughness:0.5});
    const im=new THREE.InstancedMesh(geo,mat,MAX_INSTANCES);
    im.castShadow=true;im.receiveShadow=true;im.count=0;
    im.frustumCulled=false;
    instancedMeshes[type]=im;scene.add(im);
  });
}

// ========== TNT 放置系统 ==========
function placeTNT(){
  if(!tntTexturesReady)return;
  const dir=new THREE.Vector3(0,0,1).applyQuaternion(new THREE.Quaternion().setFromEuler(player.euler));
  const target=player.position.clone().add(dir.multiplyScalar(2)).add(new THREE.Vector3(0,0.5,0));
  const bx=Math.floor(target.x),by=Math.floor(target.y),bz=Math.floor(target.z);
  const key=getBlockKey(bx,by,bz);
  if(worldData.has(key))return;
  worldData.set(key,'tnt');
  const tntGroup=new THREE.Group();
  tntGroup.position.set(bx+0.5,by+0.5,bz+0.5);
  const body=new THREE.Mesh(new THREE.BoxGeometry(0.85,0.85,0.85),[ 
    new THREE.MeshStandardMaterial({map:textures.tnt_side,roughness:0.4}),
    new THREE.MeshStandardMaterial({map:textures.tnt_side,roughness:0.4}),
    new THREE.MeshStandardMaterial({map:textures.tnt_top,roughness:0.4}),
    new THREE.MeshStandardMaterial({map:textures.tnt_bottom,roughness:0.4}),
    new THREE.MeshStandardMaterial({map:textures.tnt_side,roughness:0.4}),
    new THREE.MeshStandardMaterial({map:textures.tnt_side,roughness:0.4}),
  ]);
  body.castShadow=true;
  tntGroup.add(body);
  tntGroup.userData={bx,by,bz,fuse:TNT_FUSE_TIME,lit:false,exploded:false};
  scene.add(tntGroup);
  tntObjects.push(tntGroup);
  updateVisibleBlocks();
}

// ========== 爆炸系统 ==========
function explode(origin,r){
  const ox=Math.floor(origin.x),oy=Math.floor(origin.y),oz=Math.floor(origin.z);
  const removed=[];
  for(let x=ox-r;x<=ox+r;x++)for(let y=oy-r;y<=oy+r;y++)for(let z=oz-r;z<=oz+r;z++){
    const dx=x+0.5-origin.x,dy=y+0.5-origin.y,dz=z+0.5-origin.z;
    if(Math.sqrt(dx*dx+dy*dy+dz*dz)>r)continue;
    const k=getBlockKey(x,y,z);
    if(worldData.has(k)&&worldData.get(k)!=='bedrock'){
      const type=worldData.get(k);
      worldData.delete(k);removed.push({x:x+0.5,y:y+0.5,z:z+0.5,type:type});
      // chain explosion for TNT
      if(type==='tnt'){
        for(let to of tntObjects){
          if(to.userData.bx===x&&to.userData.by===y&&to.userData.bz===z&&!to.userData.exploded){
            to.userData.exploded=true;to.userData.fuse=0.05;
          }
        }
      }
    }
  }
  // spawn debris
  removed.forEach(b=>{
    const geom=new THREE.BoxGeometry(0.35,0.35,0.35);
    const mat=new THREE.MeshStandardMaterial({color:b.type==='leaves'?0x55aa33:(b.type==='wood'?0x8B5A2B:(b.type==='grass'?0x6b8e23:(b.type==='dirt'?0x8B6914:0x888888))),roughness:0.6});
    const mesh=new THREE.Mesh(geom,mat);
    mesh.position.copy(new THREE.Vector3(b.x,b.y,b.z));
    mesh.castShadow=true;
    const vel=new THREE.Vector3((Math.random()-0.5)*12,(Math.random()*8+2),(Math.random()-0.5)*12);
    const d={mesh,vel,radius:0.25,landed:false,life:3+Math.random()*3,removed:false};
    debrisList.push(d);scene.add(mesh);
  });
  // spawn particles
  for(let i=0;i<25;i++){
    const pg=new THREE.SphereGeometry(0.08,4,4);
    const pm=new THREE.MeshBasicMaterial({color:0xff6600});
    const particle=new THREE.Mesh(pg,pm);
    particle.position.copy(origin.clone().add(new THREE.Vector3((Math.random()-0.5)*r,(Math.random()-0.5)*r,(Math.random()-0.5)*r)));
    particle.userData={life:0.5+Math.random()*1.2};
    scene.add(particle);
    setTimeout(()=>{scene.remove(particle);},1500);
  }
  updateVisibleBlocks();
  // sync to server
  if(currentRoom){
    apiCall('sync/push',{room_id:currentRoom.id,world_changes:removed.map(b=>({bx:Math.floor(b.x),by:Math.floor(b.y),bz:Math.floor(b.z),action:'remove'}))}).catch(()=>{});
  }
}

// ========== 游戏世界初始化 ==========
function initGameWorld(){
  if(gameLoopRunning)return;
  gameLoopRunning=true;
  worldData=new Map();
  generatedColumns=new Set();
  tntObjects=[];
  debrisList=[];
  fallingTrees=[];
  onlinePlayers={};
  
  init3DEngine();
  const sp=findSpawnPoint();
  spawnX=sp.x;spawnZ=sp.z;
  player={position:new THREE.Vector3(spawnX,sp.h+3,spawnZ),velocity:new THREE.Vector3(0,0,0),euler:new THREE.Euler(0,0,0,'YXZ'),onGround:false,radius:playerRadius,speed:6,jumpForce:9,lastPlace:0};
  
  loadTextures().then(()=>{
    createInstancedMeshes();
    playerGroup=createRagdollCharacter(selectedSkin);
    playerGroup.position.copy(player.position);
    scene.add(playerGroup);
    initCamera();
    updateVisibleBlocks();
    startInputHandlers();
    startNetworkPolling();
    if(currentRoom){
      apiCall('room/start',{room_id:currentRoom.id}).catch(()=>{});
      addChatMsg('系统','欢迎来到房间 '+currentRoom.room_code+'！输入/help查看更多命令');
    }else{
      addChatMsg('系统','离线模式 — 登录后可联机');
    }
  });
  gameLoopId=requestAnimationFrame(animate);
}

// ========== 输入处理 ==========
let keys={w:false,a:false,s:false,d:false,space:false};
let joystickActive=false,joystickX=0,joystickY=0;
let touchRotX=0,touchRotY=0,touchLookActive=false;

function startInputHandlers(){
  // Keyboard
  window.addEventListener('keydown',e=>{
    if(e.key==='w'||e.key==='W')keys.w=true;if(e.key==='a'||e.key==='A')keys.a=true;
    if(e.key==='s'||e.key==='S')keys.s=true;if(e.key==='d'||e.key==='D')keys.d=true;
    if(e.code==='Space'){keys.space=true;e.preventDefault();}
    if(e.key==='f'||e.key==='F')placeTNT();
    if(e.key==='Enter'){const ci=document.getElementById('chatInput');ci.style.display=ci.style.display==='none'?'block':'none';if(ci.style.display==='block')ci.focus();}
    if(e.key==='v'||e.key==='V')isFirstPerson=!isFirstPerson;
  });
  window.addEventListener('keyup',e=>{
    if(e.key==='w'||e.key==='W')keys.w=false;if(e.key==='a'||e.key==='A')keys.a=false;
    if(e.key==='s'||e.key==='S')keys.s=false;if(e.key==='d'||e.key==='D')keys.d=false;
    if(e.code==='Space')keys.space=false;
  });
  // Chat
  document.getElementById('chatInput').addEventListener('keydown',e=>{
    if(e.key==='Enter'){
      const msg=document.getElementById('chatInput').value.trim();
      document.getElementById('chatInput').value='';
      document.getElementById('chatInput').style.display='none';
      if(msg)sendChat(msg);
    }
  });
  // Mouse look
  renderer.domElement.addEventListener('pointerdown',e=>{if(e.pointerType!=='touch')touchLookActive=true;});
  window.addEventListener('pointerup',()=>{touchLookActive=false;});
  window.addEventListener('pointermove',e=>{
    if(!touchLookActive||e.pointerType==='touch')return;
    player.euler.y-=e.movementX*0.003;player.euler.x-=e.movementY*0.003;
    player.euler.x=Math.max(-Math.PI/2.2,Math.min(Math.PI/2.2,player.euler.x));
  });
  renderer.domElement.addEventListener('contextmenu',e=>{
    e.preventDefault();
    if(e.pointerType==='mouse')placeTNT();
  });
  // Joystick
  if(isMobile){
    document.getElementById('joystickBase').style.display='block';
    const base=document.getElementById('joystickBase'),thumb=document.getElementById('joystickThumb');
    let jid=null;
    base.addEventListener('pointerdown',e=>{
      jid=e.pointerId;joystickActive=true;base.setPointerCapture(e.pointerId);
      handleJoystick(e);
    });
    base.addEventListener('pointermove',e=>{if(e.pointerId===jid)handleJoystick(e);});
    base.addEventListener('pointerup',()=>{joystickActive=false;joystickX=0;joystickY=0;thumb.style.left='32px';thumb.style.top='32px';});
    function handleJoystick(e){
      const rect=base.getBoundingClientRect();
      const cx=rect.left+rect.width/2,cy=rect.top+rect.height/2;
      let dx=e.clientX-cx,dy=e.clientY-cy;
      const dist=Math.sqrt(dx*dx+dy*dy);
      const maxR=50;
      if(dist>maxR){dx*=maxR/dist;dy*=maxR/dist;}
      joystickX=dx/maxR;joystickY=dy/maxR;
      thumb.style.left=(32+dx)+'px';thumb.style.top=(32+dy)+'px';
    }
    // touch look
    renderer.domElement.addEventListener('pointerdown',e=>{
      if(e.pointerType==='touch'&&e.target===renderer.domElement){
        touchRotX=e.clientX;touchRotY=e.clientY;touchLookActive=true;
      }
    });
    renderer.domElement.addEventListener('pointermove',e=>{
      if(touchLookActive&&e.pointerType==='touch'){
        player.euler.y-=(e.clientX-touchRotX)*0.005;
        player.euler.x-=(e.clientY-touchRotY)*0.005;
        player.euler.x=Math.max(-Math.PI/2.2,Math.min(Math.PI/2.2,player.euler.x));
        touchRotX=e.clientX;touchRotY=e.clientY;
      }
    });
  }
  // Buttons
  document.getElementById('attackBtn').addEventListener('pointerdown',()=>{if(Date.now()-player.lastPlace>300){placeTNT();player.lastPlace=Date.now();}});
  document.getElementById('jumpBtn').addEventListener('pointerdown',()=>{if(player.onGround){player.velocity.y=player.jumpForce;player.onGround=false;}});
  document.getElementById('viewBtn').addEventListener('pointerdown',()=>{isFirstPerson=!isFirstPerson;});
  // Resize
  window.addEventListener('resize',()=>{
    camera.aspect=innerWidth/innerHeight;camera.updateProjectionMatrix();
    renderer.setSize(innerWidth,innerHeight);
    composer.setSize(innerWidth,innerHeight);
  });
}

// ========== 聊天系统 ==========
function addChatMsg(name,msg){
  const box=document.getElementById('chatBox');
  const div=document.createElement('div');div.className='chat-msg';
  div.textContent='['+name+'] '+msg;
  box.appendChild(div);
  if(box.children.length>15)box.removeChild(box.firstChild);
  setTimeout(()=>{if(div.parentNode)div.remove();},8000);
}

async function sendChat(msg){
  addChatMsg(myUser.username,msg);
  if(currentRoom){
    try{
      const data=await apiCall('sync/chat',{room_id:currentRoom.id,message:msg});
      lastChatId=data.chat_id||lastChatId;
    }catch(e){}
  }
}

// ========== 网络同步 ==========
let networkTimer=0;
async function pollNetwork(){
  if(!currentRoom)return;
  try{
    const data=await apiCall('sync/pull',{room_id:currentRoom.id,last_chat_id:lastChatId});
    // Chats
    if(data.chats)data.chats.forEach(c=>{if(c.id>lastChatId)lastChatId=c.id;addChatMsg(c.username,c.message);});
    // Players
    if(data.players){
      const oldIds=new Set(Object.keys(onlinePlayers));
      data.players.forEach(p=>{
        if(p.user_id===myUser.id)return;
        oldIds.delete(String(p.user_id));
        if(!onlinePlayers[p.user_id]){
          const mesh=createRemotePlayerMesh(p.username,p.skin||'steve');
          mesh.position.set(p.pos_x||0,p.pos_y||0,p.pos_z||0);
          scene.add(mesh);
          onlinePlayers[p.user_id]={mesh,username:p.username};
        }
        const op=onlinePlayers[p.user_id];
        if(p.pos_x!==undefined)op.mesh.position.set(p.pos_x,p.pos_y,p.pos_z);
        if(p.rot_y!==undefined)op.mesh.rotation.y=p.rot_y;
      });
      oldIds.forEach(id=>{scene.remove(onlinePlayers[id].mesh);delete onlinePlayers[id];});
      updatePlayerList();
    }
    // World changes
    if(data.world_changes)data.world_changes.forEach(wc=>{
      const k=getBlockKey(wc.bx,wc.by,wc.bz);
      if(wc.action==='remove')worldData.delete(k);
      else if(wc.action==='place'&&wc.type)worldData.set(k,wc.type);
    });
  }catch(e){}
}

function startNetworkPolling(){
  setInterval(pollNetwork,1000);
}

function updatePlayerList(){
  const el=document.getElementById('playerList');
  let html='<div class="pl-item" style="color:#4fc3f7">👤 你: '+myUser.username+'</div>';
  Object.values(onlinePlayers).forEach(p=>{html+='<div class="pl-item">👤 '+p.username+'</div>';});
  el.innerHTML=html;
}

// ========== 主循环 ==========
let frameCount=0,fpsTime=0;
function animate(time){
  if(!gameLoopRunning)return;
  gameLoopId=requestAnimationFrame(animate);
  const dt=Math.min(0.1,(time-(animate.lastTime||time))/1000);
  animate.lastTime=time;
  
  // Input movement
  let mx=0,mz=0;
  if(joystickActive){mx=joystickX;mz=joystickY;}
  if(keys.w)mz+=1;if(keys.s)mz-=1;if(keys.a)mx-=1;if(keys.d)mx+=1;
  if(mx!==0||mz!==0){
    const len=Math.sqrt(mx*mx+mz*mz);mx/=len;mz/=len;
    const forward=new THREE.Vector3(0,0,1).applyQuaternion(new THREE.Quaternion().setFromEuler(new THREE.Euler(0,player.euler.y,0)));
    const right=new THREE.Vector3(1,0,0).applyQuaternion(new THREE.Quaternion().setFromEuler(new THREE.Euler(0,player.euler.y,0)));
    const vel=new THREE.Vector3();
    vel.add(forward.clone().multiplyScalar(mz*player.speed*dt));
    vel.add(right.clone().multiplyScalar(mx*player.speed*dt));
    player.velocity.x=vel.x/dt;player.velocity.z=vel.z/dt;
  }else{player.velocity.x*=0.85;player.velocity.z*=0.85;}
  if(keys.space&&player.onGround){player.velocity.y=player.jumpForce;player.onGround=false;}
  
  // Physics
  playerPhysics(dt);
  
  // TNT update
  for(let i=tntObjects.length-1;i>=0;i--){
    const t=tntObjects[i];
    t.userData.fuse-=dt;
    if(t.userData.fuse<=0&&!t.userData.exploded){
      t.userData.exploded=true;
      const pos=t.position.clone();
      explode(pos,EXPLOSION_RADIUS);
      scene.remove(t);
      tntObjects.splice(i,1);
    }
  }
  
  // Debris
  for(let i=debrisList.length-1;i>=0;i--){
    const d=debrisList[i];
    d.life-=dt;
    if(d.life<=0){d.removed=true;scene.remove(d.mesh);debrisList.splice(i,1);continue;}
    if(!d.landed){
      d.vel.y-=15*dt;
      d.mesh.position.x+=d.vel.x*dt;d.mesh.position.y+=d.vel.y*dt;d.mesh.position.z+=d.vel.z*dt;
      d.mesh.rotation.x+=d.vel.y*2*dt;d.mesh.rotation.y+=d.vel.x*2*dt;
      if(checkBlockCollision(d.mesh.position,d.radius)){d.landed=true;d.vel.set(0,0,0);}
    }
  }
  
  // Camera
  updateCam(dt);
  
  // Block update (throttled)
  frameCount++;
  if(frameCount%20===0)updateVisibleBlocks();
  
  // FPS
  fpsTime+=dt;
  if(fpsTime>=0.5){
    document.getElementById('fpsDisplay').textContent='FPS:'+Math.round(frameCount/fpsTime);
    frameCount=0;fpsTime=0;
  }
  
  // Coords
  document.getElementById('coords').textContent='X:'+Math.round(player.position.x)+' Y:'+Math.round(player.position.y)+' Z:'+Math.round(player.position.z);
  
  // Render
  composer.render();
}

// 游客自动登录
document.addEventListener('DOMContentLoaded',()=>{
  if(authToken){
    apiCall('user/me',null,'GET').then(d=>{myUser=d.user;initGameWorld();}).catch(()=>{showLoginPanel();});
  }else{showLoginPanel();}
});