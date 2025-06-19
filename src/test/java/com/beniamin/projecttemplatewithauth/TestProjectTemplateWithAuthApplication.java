package com.beniamin.projecttemplatewithauth;

import org.springframework.boot.SpringApplication;

public class TestProjectTemplateWithAuthApplication {

	public static void main(String[] args) {
		SpringApplication.from(ProjectTemplateWithAuthApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
