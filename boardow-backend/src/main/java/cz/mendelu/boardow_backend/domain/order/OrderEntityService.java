package cz.mendelu.boardow_backend.domain.order;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class OrderEntityService {

    private final OrderEntityRepository orderEntityRepository;
    private final StatusRepository  statusRepository;

}

