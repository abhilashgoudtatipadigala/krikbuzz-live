package com.krikbuzz.ws;
import com.fasterxml.jackson.databind.ObjectMapper;import com.krikbuzz.repo.BallRepository;import com.krikbuzz.model.Ball;import org.springframework.stereotype.Component;import org.springframework.web.socket.*;import org.springframework.web.socket.handler.TextWebSocketHandler;import java.net.URI;import java.util.*;import java.util.concurrent.*;
@Component public class LiveHub extends TextWebSocketHandler {
 private final Map<String,Set<WebSocketSession>> sessions=new ConcurrentHashMap<>();private final Map<String,Object> locks=new ConcurrentHashMap<>();private final ObjectMapper mapper=new ObjectMapper().findAndRegisterModules();private final BallRepository balls;
 public LiveHub(BallRepository b){balls=b;}
 public void afterConnectionEstablished(WebSocketSession s)throws Exception{String m=param(s.getUri(),"matchId");long since=longParam(s.getUri(),"since");Object lock=locks.computeIfAbsent(m,k->new Object());synchronized(lock){for(Ball b:balls.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(m,since)){s.sendMessage(new TextMessage(mapper.writeValueAsString(Map.of("type","ball","seq",b.seq,"ball",b))));}sessions.computeIfAbsent(m,k->ConcurrentHashMap.newKeySet()).add(s);s.getAttributes().put("matchId",m);}}
 public void afterConnectionClosed(WebSocketSession s,CloseStatus status){Object m=s.getAttributes().get("matchId");if(m!=null)sessions.getOrDefault(m,Set.of()).remove(s);}
 public void broadcast(String matchId,Object message){Object lock=locks.computeIfAbsent(matchId,k->new Object());synchronized(lock){try{String json=mapper.writeValueAsString(message);for(WebSocketSession s:sessions.getOrDefault(matchId,Set.of())){if(s.isOpen())try{s.sendMessage(new TextMessage(json));}catch(Exception ignored){}}}catch(Exception ignored){}}}
 private String param(URI u,String key){if(u==null||u.getQuery()==null)return "demo";for(String p:u.getQuery().split("&")){String[] a=p.split("=",2);if(a.length==2&&a[0].equals(key))return a[1];}return "demo";}
 private long longParam(URI u,String key){try{return Long.parseLong(param(u,key));}catch(Exception e){return 0;}}
}
