/* Host-side lifecycle model, not an iOS framework integration test. */
#include <pthread.h>
#include <stdatomic.h>
#include <stdbool.h>
#include <stdio.h>
#include <stdlib.h>
#include <unistd.h>
#include <sys/wait.h>
static atomic_bool finishing;
static atomic_uint bits;
static atomic_uint calls;
static int output;
static void finish(void) { if (!atomic_exchange(&finishing,true)) {char c='X';write(output,&c,1); atomic_fetch_add(&calls,1);} }
static void complete(unsigned b) {if ((atomic_fetch_or(&bits,b)|b)==3)finish();}
static void *late(void *unused) {usleep(40000);complete(1);complete(2);return NULL;}
static int late_test(void) {atomic_store(&finishing,false);atomic_store(&bits,0);atomic_store(&calls,0);pthread_t t;pthread_create(&t,NULL,late,NULL);finish();pthread_join(t,NULL);return atomic_load(&calls)==1;}
static int normal_test(void) {atomic_store(&finishing,false);atomic_store(&bits,0);atomic_store(&calls,0);complete(1);complete(2);complete(1);return atomic_load(&calls)==1;}
static int exit_test(void) {int p[2];pipe(p);pid_t pid=fork();if(pid==0){close(p[0]);output=p[1];atomic_store(&finishing,false);pthread_t t;pthread_create(&t,NULL,late,NULL);finish();_Exit(4);}close(p[1]);int count=0;char c;while(read(p[0],&c,1)==1)count++;close(p[0]);int status;waitpid(pid,&status,0);return count==1&&WIFEXITED(status)&&WEXITSTATUS(status)==4;}
int main(void) {output=dup(1);int a=normal_test();int b=late_test();int c=exit_test();printf("\nnormal_completion=%s timeout_then_late_completion=%s process_exit_cancels_late_threads=%s\n",a?"PASS":"FAIL",b?"PASS":"FAIL",c?"PASS":"FAIL");return !(a&&b&&c);}
