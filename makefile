all:
	./dry_run.sh
	sleep 2
	make build
	make submission
	make check_submission
	echo "All complete!"

all_no_dry_run:
	make build
	make submission
	make check_submission
	echo "All complete!"

build:
	./mvnw clean package
	docker build -t ilp:cw2 .

init_files:
	@if [ -e rakantotah-assignment2.zip ]; then \
          		echo "Submission zip exists -> Removing"; \
          		rm -rf ./rakantotah-assignment2.zip; \
          	fi
	@if [ -e rakantotah-assignment2 ]; then \
          		echo "Submission directory exists -> Removing"; \
          		rm -rf ./rakantotah-assignment2; \
          	fi
	@if [ -e ilp_submission_image.tar ]; then \
      		echo "Submission image exists -> Removing"; \
      		rm -rf ./ilp_submission_image.tar; \
      fi

submission:
	make init_files
	mkdir rakantotah-assignment2
	mkdir rakantotah-assignment2/source
	docker save ilp:cw2 -o ./rakantotah-assignment2/ilp_submission_image.tar
	cp -r ./src ./rakantotah-assignment2/source
	cp ./Dockerfile ./pom.xml ./docker-compose.yml ./rakantotah-assignment2/source
	zip -r ./rakantotah-assignment2.zip ./rakantotah-assignment2

check_submission:
	./check_submission.sh ./rakantotah-assignment2/ilp_submission_image.tar