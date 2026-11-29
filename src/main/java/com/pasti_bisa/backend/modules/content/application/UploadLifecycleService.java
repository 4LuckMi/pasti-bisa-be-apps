package com.pasti_bisa.backend.modules.content.application;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.dao.CannotAcquireLockException;
import com.pasti_bisa.backend.modules.content.application.dto.UploadLifecycleDtos.*;
import com.pasti_bisa.backend.shared.web.*;
@Service
public class UploadLifecycleService {
 private final UploadLifecycleRepository repository;private final TransactionTemplate transactions;
 public UploadLifecycleService(UploadLifecycleRepository repository,PlatformTransactionManager manager){this.repository=repository;transactions=new TransactionTemplate(manager);}
 @org.springframework.transaction.annotation.Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
 public PageResponse<UploadHistoryItem> history(String email,UploadHistoryQuery q){return repository.history(email,q);}
 @org.springframework.transaction.annotation.Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
 public CollectionSummary summary(UUID id){return repository.summary(id);}
 public UploadHistoryItem mutate(String email,UUID id,boolean workbook,boolean restore,UploadMutation body){
  try{return transactions.execute(status->repository.mutate(email,id,workbook,restore,body));}
  catch(CannotAcquireLockException busy){throw new BusinessException(409,"IMPORT_BUSY","Upload is changing; reload and try again");}
  catch(org.springframework.jdbc.UncategorizedSQLException failure){
   if("55P03".equals(failure.getSQLException().getSQLState()))throw new BusinessException(409,"IMPORT_BUSY","Upload is changing; reload and try again");
   throw failure;
  }
 }
}
