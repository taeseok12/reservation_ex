package com.example.demo;


import com.example.demo.domain.Room;
import com.example.demo.domain.RoomStatus;
import com.example.demo.repo.RoomRepository;
import com.example.demo.service.LockOrchestrator;
import com.example.demo.service.RoomLockedException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;


import java.util.concurrent.*;


import static org.assertj.core.api.Assertions.*;


@SpringBootTest
@TestPropertySource(properties = {
// 테스트에서는 보유 시간을 짧게(3초)로 줄여 빠르게 종료
// 컨트롤러엔 직접 들어가지 않고 오케스트레이터를 호출
})
class ConcurrencyTest {


@Autowired LockOrchestrator orchestrator;
@Autowired RoomRepository roomRepository;


@Test
void only_one_user_can_enter_same_room() throws Exception {
Room r = roomRepository.findById(1L).orElseThrow();
assertThat(r.getStatus()).isEqualTo(RoomStatus.AVAILABLE);


ExecutorService es = Executors.newFixedThreadPool(2);
Callable<Boolean> t1 = () -> { orchestrator.enter(1L, 3); return true; };
Callable<Boolean> t2 = () -> { orchestrator.enter(1L, 3); return true; };


Future<Boolean> f1 = es.submit(t1);
Future<Boolean> f2 = es.submit(t2);


int success = 0; int failures = 0;
for (Future<Boolean> f : new Future[]{f1,f2}) {
try { f.get(); success++; }
catch (ExecutionException ee) {
if (ee.getCause() instanceof RoomLockedException) failures++; else throw ee;
}
}
es.shutdownNow();


assertThat(success).isEqualTo(1);
assertThat(failures).isEqualTo(1);
}
}